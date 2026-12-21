// SPDX-License-Identifier: Apache-2.0
#pragma once

#include "policy.h"
#include <openssl/evp.h>
#include <openssl/pem.h>
#include <array>
#include <locale>

namespace leo {

constexpr const char* packageManifest = "META-INF/keyshell/install-v1";
constexpr const char* packageSignature = "META-INF/keyshell/install-v1.sig";
constexpr const char* sdManifest = "install-v1";
constexpr const char* sdSignature = "install-v1.sig";
constexpr size_t maxManifestBytes = 1024;
constexpr size_t signatureBytes = 384;  // RSA-3072 with SHA-256
constexpr const char* signedSdOwner(bool android) {
    return android ? "LEO_ANDROID_SD_STORAGE_V2_695d\n" : "LEO_KAIOS_SD_STORAGE_V2_695d\n";
}

struct SignedImage {
    std::string sha;
    uint64_t offset;
    uint32_t compressed;
    uint32_t crc;
    uint16_t method;
};

struct SignedPackage {
    bool android;
    bool supportsSd;
    std::array<SignedImage, 3> images;
};

inline bool authorizedManifest(const std::string& manifest, const std::string& signature,
                               const char* publicKey, SignedPackage* package) {
    if (!*publicKey || manifest.empty() || manifest.size() > maxManifestBytes ||
        signature.size() != signatureBytes) return false;
    BIO* pem = BIO_new_mem_buf(publicKey, -1);
    if (!pem) return false;
    EVP_PKEY* key = PEM_read_bio_PUBKEY(pem, nullptr, nullptr, nullptr);
    BIO_free(pem);
    EVP_MD_CTX* ctx = EVP_MD_CTX_create();
    const bool verified = key && ctx && EVP_PKEY_id(key) == EVP_PKEY_RSA &&
        EVP_PKEY_bits(key) == 3072 &&
        EVP_DigestVerifyInit(ctx, nullptr, EVP_sha256(), nullptr, key) == 1 &&
        EVP_DigestVerifyUpdate(ctx, manifest.data(), manifest.size()) == 1 &&
        EVP_DigestVerifyFinal(ctx, reinterpret_cast<const unsigned char*>(signature.data()),
                              signature.size()) == 1;
    if (ctx) EVP_MD_CTX_destroy(ctx);
    EVP_PKEY_free(key);
    if (!verified) return false;

    std::istringstream input(manifest);
    input.imbue(std::locale::classic());
    std::string format, device, platform, sdAbi;
    if (!std::getline(input, format) || format != "KEYSHELL-ROM/1" ||
        !std::getline(input, device) || device != "nokia-leo-ta1286-695d" ||
        !std::getline(input, platform) || (platform != "android" && platform != "kaios") ||
        !std::getline(input, sdAbi) || (sdAbi != "leo-sd-v1" && sdAbi != "internal-only"))
        return false;
    package->android = platform == "android";
    package->supportsSd = sdAbi == "leo-sd-v1";
    const unsigned count = package->android ? 3 : 2;
    for (unsigned i = 0; i < count; ++i) {
        std::string row;
        if (!std::getline(input, row)) return false;
        std::istringstream fields(row);
        fields.imbue(std::locale::classic());
        auto& image = package->images[i];
        unsigned method;
        if (!(fields >> image.sha >> image.offset >> image.compressed >> image.crc >> method) ||
            fields.peek() != std::char_traits<char>::eof() || image.sha.size() != 64 ||
            image.sha.find_first_not_of("0123456789abcdef") != std::string::npos ||
            !image.compressed || (method != 0 && method != 8)) return false;
        image.method = method;
        // The signed format has one canonical spelling for every numeric field.
        if (row != image.sha + " " + std::to_string(image.offset) + " " +
            std::to_string(image.compressed) + " " + std::to_string(image.crc) + " " +
            std::to_string(image.method)) return false;
    }
    return input.peek() == std::char_traits<char>::eof();
}

}  // namespace leo
