"""Convert a verified Leo ROM snapshot into a signed KeyShell Recovery ZIP."""

import argparse
import importlib.util
import shutil
import subprocess
import tempfile
import zipfile
from pathlib import Path


ROOT = Path(__file__).resolve().parent
spec = importlib.util.spec_from_file_location('build_leo_recovery', ROOT / 'build-leo-recovery.py')
recovery = importlib.util.module_from_spec(spec)
spec.loader.exec_module(recovery)

MANIFEST = 'META-INF/keyshell/install-v1'
SIGNATURE = MANIFEST + '.sig'


def manifest_bytes(path, meta, platform, sd):
    expected_schema = 2 if platform == 'android' else 1
    if meta['schema'] != expected_schema:
        raise ValueError(f'The {platform} ROM requires snapshot schema {expected_schema}')
    rows = ['KEYSHELL-ROM/1', 'nokia-leo-ta1286-695d', platform, 'leo-sd-v1' if sd else 'internal-only']
    for name in recovery.bundle.flash_order(meta):
        member = f'images/{name}.img'
        image = meta['files'][member]
        offset, compressed, _, crc, method = recovery.zip_descriptor(path, member, image['bytes'])
        rows.append(f"{image['sha256']} {offset} {compressed} {crc} {method}")
    return ('\n'.join(rows) + '\n').encode('ascii')


def sign_rom(source, output, platform, sd, signing_key, openssl):
    if output.exists():
        raise FileExistsError(output)
    with tempfile.TemporaryDirectory(prefix='keyshell-rom-', dir=output.parent) as temp:
        work = Path(temp)
        staged = work / 'rom.zip'
        shutil.copyfile(source, staged)
        meta = recovery.bundle.verify(staged)
        # A schema 1 snapshot is also used for older Android updates. Only accept the
        # verified stock restore for the built-in KaiOS ramdisk on this handset.
        if platform == 'kaios':
            for name in ('system', 'boot'):
                if meta['files'][f'images/{name}.img']['sha256'] != recovery.bundle.STOCK_BACKUPS[f'{name}-kaios.img'][1]:
                    raise ValueError('KaiOS ZIP must contain the original boot and system from this Nokia')
        manifest = manifest_bytes(staged, meta, platform, sd)
        body = work / 'manifest'
        signature = work / 'signature'
        body.write_bytes(manifest)
        subprocess.run([openssl, 'dgst', '-sha256', '-sign', str(signing_key),
                        '-out', str(signature), str(body)], check=True)
        if signature.stat().st_size != 384:
            raise ValueError('A 3072-bit RSA signing key is required')
        public = work / 'public.pem'
        subprocess.run([openssl, 'rsa', '-in', str(signing_key), '-pubout', '-out', str(public)], check=True)
        subprocess.run([openssl, 'dgst', '-sha256', '-verify', str(public), '-signature', str(signature),
                        str(body)], check=True)
        with zipfile.ZipFile(staged, 'a', compression=zipfile.ZIP_STORED) as archive:
            archive.writestr(MANIFEST, manifest)
            archive.writestr(SIGNATURE, signature.read_bytes())
        # ZIP append updates the directory. All signed image offsets must remain valid.
        if manifest_bytes(staged, meta, platform, sd) != manifest:
            raise ValueError('Signed ZIP image offsets changed during packaging')
        # Publish only a complete file and avoid overwriting a concurrently created ZIP.
        output.hardlink_to(staged)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('source', type=Path, help='Existing verified Leo snapshot ZIP')
    parser.add_argument('--platform', required=True, choices=('android', 'kaios'))
    parser.add_argument('--enable-sd', action='store_true',
                        help='Declare the ROM compatible with Recovery’s Leo SD boot ABI v1')
    parser.add_argument('--signing-key', required=True, type=Path, help='Private RSA-3072 PEM key')
    parser.add_argument('--openssl', default='openssl', help='Path to the OpenSSL executable')
    parser.add_argument('--output', required=True, type=Path, help='New signed ROM ZIP')
    args = parser.parse_args()
    sign_rom(args.source, args.output, args.platform, args.enable_sd, args.signing_key, args.openssl)
    print(f'Signed KeyShell ROM: {args.output}')


if __name__ == '__main__':
    main()
