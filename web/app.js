// Scroll-reveal (Apple-style easing)
const observer = new IntersectionObserver((entries) => {
  entries.forEach((entry) => {
    if (entry.isIntersecting) {
      entry.target.classList.add('in-view');
      // Trigger animated bars or counters inside revealed blocks
      entry.target.querySelectorAll('[data-width]').forEach((bar) => {
        bar.style.width = bar.dataset.width;
      });
      entry.target.querySelectorAll('[data-count]').forEach((el) => {
        if (!el.dataset.done) {
          el.dataset.done = '1';
          animateCount(el);
        }
      });
    }
  });
}, { threshold: 0.14 });

document.querySelectorAll('.reveal').forEach((el) => observer.observe(el));

function animateCount(el) {
  const target = parseFloat(el.dataset.count);
  const prefix = el.dataset.prefix || '';
  const suffix = el.dataset.suffix || '';
  const decimals = parseInt(el.dataset.decimals || '0', 10);
  const start = performance.now();
  const duration = 900;

  function step(now) {
    const t = Math.min(1, (now - start) / duration);
    const eased = 1 - Math.pow(1 - t, 3);
    const val = (target * eased).toFixed(decimals);
    el.textContent = `${prefix}${val}${suffix}`;
    if (t < 1) requestAnimationFrame(step);
  }
  requestAnimationFrame(step);
}

// Device mockup tab switch
document.querySelectorAll('[data-tab]').forEach((btn) => {
  btn.addEventListener('click', () => {
    const tab = btn.dataset.tab;
    ['patient', 'gradcam', 'doctor'].forEach((k) => {
      document.getElementById('pane-' + k).classList.toggle('hidden', k !== tab);
      document.getElementById('t-' + k).classList.toggle('active', k === tab);
    });
  });
});

// 13-class interactive explorer
const classes13 = [
  { code: 'mel', name: 'Melanom Şüphesi', risk: 'Yüksek Öncelik', f1: '0.6161', desc: 'Melanositlerden gelişen yüksek riskli pigmentli lezyon şüphesi. Erken dermoskopik muayene önceliklidir.' },
  { code: 'bcc', name: 'Bazal Hücreli Karsinom', risk: 'Yüksek Öncelik', f1: '0.8102', desc: 'En sık görülen malign deri tümörü şüphesi. İyileşmeyen yara veya parlak nodül şeklinde görülebilir.' },
  { code: 'akiec', name: 'Aktinik Keratoz / İEK', risk: 'Yüksek Öncelik', f1: '0.7467', desc: 'Güneş hasarına bağlı prekanseröz veya intraepitelyal pürüzlü lezyon grubu.' },
  { code: 'bkl', name: 'Benign Keratoz Benzeri', risk: 'Orta / Takip', f1: '0.7184', desc: 'Genellikle iyi huylu seboreik keratoz veya solar lentigo grubu.' },
  { code: 'df', name: 'Dermatofibrom', risk: 'Orta / Takip', f1: '0.7626', desc: 'Dermal yerleşimli, çoğunlukla iyi huylu sert nodüler cilt lezyonu.' },
  { code: 'nv', name: 'Melanositik Nevüs (Ben)', risk: 'Düşük Öncelik', f1: '0.9018', desc: 'Sıradan iyi huylu pigmentli ben grubu. ABCDE değişimi yoksa rutin gözlem yeterlidir.' },
  { code: 'vasc', name: 'Vasküler Lezyon', risk: 'Orta / Takip', f1: '0.8153', desc: 'Anjiyom veya hemanjiyom gibi damarsal kökenli kırmızı ve mor lezyonlar.' },
  { code: 'acne', name: 'Akne / Sivilce', risk: 'Düşük Öncelik', f1: '0.9167', desc: 'Pilosebase ünite kaynaklı inflamatuar veya komedonal akne bulgusu.' },
  { code: 'eczema', name: 'Egzama / Dermatit', risk: 'Belirtiye Bağlı', f1: '0.7444', desc: 'Kızarıklık, kuruluk ve kaşıntı ile seyreden yüzeysel inflamatuar bulgu.' },
  { code: 'infectious', name: 'Enfeksiyöz / Mantar', risk: 'Belirtiye Bağlı', f1: '0.7439', desc: 'Mantar, bakteriyel veya viral yüzeysel deri enfeksiyonu şüphesi.' },
  { code: 'psoriasis', name: 'Psoriasis (Sedef)', risk: 'Belirtiye Bağlı', f1: '0.7672', desc: 'Keskin sınırlı eritemli skuamlı plaklarla seyreden dermatoz.' },
  { code: 'warts', name: 'Verruka (Siğil)', risk: 'Düşük Öncelik', f1: '0.7970', desc: 'HPV ilişkili iyi huylu epidermal proliferasyon.' },
  { code: 'normal', name: 'Normal Cilt', risk: 'Düşük Öncelik', f1: '0.9761', desc: 'Belirgin patolojik lezyon izlenmeyen sağlıklı cilt görünümü.' }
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
    btn.className = 'apple-pill' + (idx === i ? ' active' : '');
    btn.textContent = x.code;
    btn.addEventListener('click', () => selectClass(idx));
    pillsContainer.appendChild(btn);
  });
  titleEl.textContent = `${c.name} (${c.code})`;
  metaEl.textContent = `Test F1: ${c.f1} • ${c.risk}`;
  descEl.textContent = c.desc;
}
selectClass(0);
