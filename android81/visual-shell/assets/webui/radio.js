(() => {
  const api = window.KeyShellWeb;
  const $ = id => document.getElementById(id);
  const endpoint = '/api/radio/stations';
  let stations = [], catalogCount = 0, editing = '', generation = 0, busy = false;

  const allowed = () => {
    const {live, model} = api.state();
    return live && model.account.role === 'admin';
  };
  const create = (tag, text) => {
    const node = document.createElement(tag);
    node.textContent = text;
    return node;
  };
  const fold = value => value.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLocaleLowerCase('ro');

  function button(label, action) {
    const node = create('button', label);
    node.type = 'button';
    node.onclick = action;
    return node;
  }

  function pickOptions(id, label, values) {
    const picker = $(id);
    const previous = picker.value;
    picker.replaceChildren(new Option(label, ''));
    values.forEach((name, value) => picker.add(new Option(name, value)));
    picker.value = values.has(previous) ? previous : '';
  }

  function render() {
    const query = fold($('radio-search').value.trim());
    const country = $('radio-country').value;
    const genre = $('radio-genre').value;
    const scope = $('radio-scope').value;
    const list = $('radio-list');
    const rows = stations.filter(station => (!query || fold(station.name).includes(query))
      && (!country || station.countryCode === country) && (!genre || station.genreId === genre)
      && (scope !== 'favorites' || station.favorite) && (scope !== 'personal' || station.personal));
    $('radio-count').textContent = rows.length + ' rezultate · ' + catalogCount + ' în catalog';
    list.replaceChildren();
    if (!rows.length) list.append(create('li', 'Niciun post pentru această selecție.'));
    for (const station of rows) {
      const row = create('li', '');
      const title = create('div', '');
      title.append(create('strong', station.name),
        create('small', [station.country, station.detail].filter(Boolean).join(' · ')));
      const actions = create('div', '');
      actions.className = 'radio-actions';
      const star = button(station.favorite ? '★' : '☆', () => run(() => change({
        action: 'favorite', url: station.url, favorite: !station.favorite
      })));
      star.setAttribute('aria-label', (station.favorite ? 'Elimină din favorite: ' : 'Adaugă la favorite: ') + station.name);
      star.setAttribute('aria-pressed', String(station.favorite));
      actions.append(star);
      if (station.personal) {
        actions.append(button('Editează', () => edit(station)), button('Șterge', () => {
          if (window.confirm('Ștergi postul „' + station.name + '”?')) run(async () => {
            await change({action: 'delete', url: station.url});
            if (editing === station.url) edit(null);
          });
        }));
      }
      row.append(title, actions);
      list.append(row);
    }
  }

  function edit(station) {
    editing = station ? station.url : '';
    $('radio-form-title').textContent = station ? 'Editează postul' : 'Adaugă post personal';
    $('radio-name').value = station ? station.name : '';
    $('radio-url').value = editing;
    $('radio-cancel').hidden = !station;
    if (station) $('radio-name').focus();
  }

  async function load(data) {
    const local = generation;
    const response = await api.request(endpoint, data ? {
      method: 'POST', headers: {'Content-Type': 'application/json'}, body: JSON.stringify(data)
    } : {});
    const result = await response.json();
    if (!allowed() || local !== generation) return false;
    stations = result.stations;
    catalogCount = result.catalogCount;
    const groups = (key, name) => new Map(stations.filter(item => item[key]).map(item => [item[key], item[name]]));
    pickOptions('radio-country', 'Toate țările', groups('countryCode', 'country'));
    pickOptions('radio-genre', 'Toate genurile', groups('genreId', 'genre'));
    render();
    return true;
  }

  async function change(data) {
    if (await load(data)) api.notice('Lista radio a fost actualizată pe Nokia.');
  }

  async function run(action) {
    if (!allowed() || busy) return;
    busy = true;
    $('radio-reload').disabled = true;
    try { await action(); }
    catch (error) { api.notice(error.message, true); }
    finally { busy = false; $('radio-reload').disabled = !allowed(); }
  }

  function access() {
    const enabled = allowed();
    $('radio-library').hidden = !enabled;
    $('radio-note').hidden = enabled;
    $('radio-reload').disabled = !enabled || busy;
    if (enabled) return;
    generation++;
    stations = [];
    catalogCount = 0;
    $('radio-list').replaceChildren();
    $('radio-count').textContent = '';
    pickOptions('radio-country', 'Toate țările', new Map());
    pickOptions('radio-genre', 'Toate genurile', new Map());
    $('radio-search').value = '';
    $('radio-scope').value = 'all';
    edit(null);
  }

  $('radio-search').oninput = render;
  for (const id of ['radio-country', 'radio-genre', 'radio-scope']) $(id).onchange = render;
  $('radio-reload').onclick = () => run(() => load());
  $('radio-cancel').onclick = () => edit(null);
  $('radio-form').onsubmit = event => {
    event.preventDefault();
    run(async () => {
      const data = {action: editing ? 'edit' : 'add', name: $('radio-name').value.trim(), url: $('radio-url').value.trim()};
      if (editing) data.oldUrl = editing;
      if (await load(data)) {
        edit(null);
        $('radio-scope').value = 'personal';
        $('radio-search').value = '';
        $('radio-country').value = '';
        $('radio-genre').value = '';
        render();
        api.notice('Postul a fost salvat pe Nokia.');
      }
    });
  };
  window.addEventListener('keyshell-session', access);
  window.addEventListener('keyshell-tab', event => {
    if (event.detail === 'radio') run(() => load());
  });
  access();
})();
