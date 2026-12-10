const root = document.documentElement;
const themeBtn = document.getElementById('themeBtn');
const saved = localStorage.getItem('dermaiz-theme');
if (saved === 'dark' || (!saved && window.matchMedia('(prefers-color-scheme: dark)').matches)) {
  root.classList.add('dark');
  themeBtn.textContent = 'Açık Tema';
}
themeBtn.addEventListener('click', () => {
  root.classList.toggle('dark');
  const d = root.classList.contains('dark');
  localStorage.setItem('dermaiz-theme', d ? 'dark' : 'light');
  themeBtn.textContent = d ? 'Açık Tema' : 'Koyu Tema';
});

function setTab(k) {
  ['patient', 'gradcam', 'doctor'].forEach((t) => {
    document.getElementById('pane-' + t).classList.toggle('hidden', t !== k);
    document.getElementById('t-' + t).className = t === k ? 'active' : '';
  });
}

document.querySelectorAll('[data-tab]').forEach((btn) => {
  btn.addEventListener('click', () => setTab(btn.dataset.tab));
});

const classes13 = [
  { code: 'mel', name: 'Melanom Şüphesi', risk: 'Yüksek Risk', f1: '0.6161', desc: 'Melanositlerden gelişen yüksek riskli pigmentli lezyon şüphesi.' },
  { code: 'bcc', name: 'Bazal Hücreli Karsinom', risk: 'Yüksek Risk', f1: '0.8102', desc: 'En sık görülen malign deri tümörü şüphesi.' },
  { code: 'akiec', name: 'Aktinik Keratoz / İEK', risk: 'Yüksek Risk', f1: '0.7467', desc: 'Güneş hasarına bağlı prekanseröz/intraepitelyal lezyon grubu.' },
  { code: 'bkl', name: 'Benign Keratoz Benzeri', risk: 'Orta / Takip', f1: '0.7184', desc: 'Genellikle iyi huylu seboreik keratoz veya solar lentigo grubu.' },
  { code: 'df', name: 'Dermatofibrom', risk: 'Orta / Takip', f1: '0.7626', desc: 'Dermal yerleşimli, çoğunlukla iyi huylu sert nodüler lezyon.' },
  { code: 'nv', name: 'Melanositik Nevüs (Ben)', risk: 'Düşük Risk', f1: '0.9018', desc: 'Sıradan iyi huylu pigmentli ben grubu.' },
  { code: 'vasc', name: 'Vasküler Lezyon', risk: 'Orta / Takip', f1: '0.8153', desc: 'Anjiyom veya hemanjiyom gibi damarsal kökenli lezyonlar.' },
  { code: 'acne', name: 'Akne / Sivilce', risk: 'Düşük Risk', f1: '0.9167', desc: 'Pilosebase ünite kaynaklı inflamatuar veya komedonal akne bulgusu.' },
  { code: 'eczema', name: 'Egzama / Dermatit', risk: 'Belirtiye Bağlı', f1: '0.7444', desc: 'Kızarıklık, kuruluk ve kaşıntı ile seyreden yüzeysel inflamatuar bulgu.' },
  { code: 'infectious', name: 'Enfeksiyöz / Mantar', risk: 'Belirtiye Bağlı', f1: '0.7439', desc: 'Mantar, bakteriyel veya viral yüzeysel deri enfeksiyonu şüphesi.' },
  { code: 'psoriasis', name: 'Psoriasis (Sedef)', risk: 'Belirtiye Bağlı', f1: '0.7672', desc: 'Keskin sınırlı eritemli skuamlı plaklarla seyreden dermatoz.' },
  { code: 'warts', name: 'Verruka (Siğil)', risk: 'Düşük Risk', f1: '0.7970', desc: 'HPV ilişkili iyi huylu epidermal proliferasyon.' },
  { code: 'normal', name: 'Normal Cilt', risk: 'Düşük Risk', f1: '0.9761', desc: 'Belirgin patolojik lezyon izlenmeyen sağlıklı cilt görünümü.' }
];

const pillsContainer = document.getElementById('classPills');
const titleEl = document.getElementById('clsTitle');
const metaEl = document.getElementById('clsMeta');
const descEl = document.getElementById('clsDesc');

function selectClass(i) {
  const c = classes13[i];
  pillsContainer.replaceChildren();
  classes13.forEach((x, idx) => {
    const btn = document.createElement('button');
    btn.type = 'button';
    btn.className = 'pill' + (idx === i ? ' active' : '');
    btn.textContent = x.code;
    btn.addEventListener('click', () => selectClass(idx));
    pillsContainer.appendChild(btn);
  });
  titleEl.textContent = `${c.name} (${c.code})`;
  metaEl.textContent = `Test F1: ${c.f1} • ${c.risk}`;
  descEl.textContent = c.desc;
}
selectClass(0);
