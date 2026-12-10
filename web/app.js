// 1. Top scroll progress bar
const progressEl = document.getElementById('scrollProgress');
window.addEventListener('scroll', () => {
  const maxScroll = document.documentElement.scrollHeight - window.innerHeight;
  const pct = maxScroll > 0 ? (window.scrollY / maxScroll) * 100 : 0;
  if (progressEl) progressEl.style.width = `${pct}%`;
}, { passive: true });

// 2. Apple-style scroll reveal + counters + animated bars
const observer = new IntersectionObserver((entries) => {
  entries.forEach((entry) => {
    if (entry.isIntersecting) {
      entry.target.classList.add('in-view');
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
  const duration = 1050;

  function step(now) {
    const t = Math.min(1, (now - start) / duration);
    const eased = 1 - Math.pow(1 - t, 4);
    el.textContent = `${prefix}${(target * eased).toFixed(decimals)}${suffix}`;
    if (t < 1) requestAnimationFrame(step);
  }
  requestAnimationFrame(step);
}

// 3. 3D Mouse Tilt on Titanium iPhone Mockup
const deviceStage = document.getElementById('heroDevice');
if (deviceStage) {
  deviceStage.addEventListener('mousemove', (e) => {
    const rect = deviceStage.getBoundingClientRect();
    const x = (e.clientX - rect.left) / rect.width - 0.5;
    const y = (e.clientY - rect.top) / rect.height - 0.5;
    deviceStage.style.transform = `rotateY(${x * 12}deg) rotateX(${-y * 10}deg) translateY(-4px)`;
  });
  deviceStage.addEventListener('mouseleave', () => {
    deviceStage.style.transform = 'rotateY(0deg) rotateX(0deg) translateY(0)';
  });
}

// 4. Cursor-tracking spotlight on Bento cards
document.querySelectorAll('.bento-card').forEach((card) => {
  card.addEventListener('mousemove', (e) => {
    const rect = card.getBoundingClientRect();
    card.style.setProperty('--mx', `${e.clientX - rect.left}px`);
    card.style.setProperty('--my', `${e.clientY - rect.top}px`);
  });
});

// 5. Device mockup tab switch
function switchDeviceTab(tab) {
  ['patient', 'gradcam', 'doctor'].forEach((k) => {
    const pane = document.getElementById('pane-' + k);
    const btn = document.getElementById('t-' + k);
    if (pane) pane.classList.toggle('hidden', k !== tab);
    if (btn) btn.classList.toggle('active', k === tab);
  });
}

document.querySelectorAll('[data-tab]').forEach((btn) => {
  btn.addEventListener('click', () => switchDeviceTab(btn.dataset.tab));
});

// 6. Sticky Story Step Synchronization
const storySteps = document.querySelectorAll('.story-step');
const storyTitle = document.getElementById('storyScreenTitle');
const storyDesc = document.getElementById('storyScreenDesc');
const storyBadge = document.getElementById('storyScreenBadge');
const storyData = {
  1: { badge: 'ADIM 01 • KALİTE DENETİMİ', title: 'OpenCV Netlik & Işık Kontrolü', desc: 'Bulanık veya aşırı parlak görüntüler analize girmeden elenir; hasta net çekim için yönlendirilir.' },
  2: { badge: 'ADIM 02 • EFFICIENTNET-B2', title: '4-Yönlü TTA + Grad-CAM XAI', desc: 'Model 4 farklı açıdan değerlendirme yapar, T=1.5 ile kalibre edilir ve odak haritası üretir.' },
  3: { badge: 'ADIM 03 • HEKİM TRİYAJI', title: 'Zaman İçi Takip & MHRS', desc: 'Hekim önceki ve güncel lezyonu yan yana inceler; son öncelik kararını verir ve hastayı yönlendirir.' }
};

function activateStory(stepNum) {
  storySteps.forEach((s) => s.classList.toggle('active-step', s.dataset.step === String(stepNum)));
  const d = storyData[stepNum];
  if (d && storyTitle && storyDesc && storyBadge) {
    storyBadge.textContent = d.badge;
    storyTitle.textContent = d.title;
    storyDesc.textContent = d.desc;
  }
}

storySteps.forEach((s) => {
  s.addEventListener('click', () => activateStory(s.dataset.step));
});

const storyObserver = new IntersectionObserver((entries) => {
  entries.forEach((entry) => {
    if (entry.isIntersecting) {
      activateStory(entry.target.dataset.step);
    }
  });
}, { threshold: 0.65 });
storySteps.forEach((s) => storyObserver.observe(s));

// 7. 13-class interactive explorer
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
