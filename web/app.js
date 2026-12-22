/* ==========================================================================
   Dermaİz — Enhanced Interactive Motion & Keynote Micro-Interactions
   ========================================================================== */

(() => {
  const prefersReduced = window.matchMedia("(prefers-reduced-motion: reduce)").matches;

  /* ------------------------------------------------------------------------
     1. Scroll Progress Bar + Frosted Header Depth
     ------------------------------------------------------------------------ */
  const progressBar = document.getElementById("scrollProgress");
  const header = document.querySelector("header");

  const updateScrollChrome = () => {
    const scrollTop = window.scrollY;
    const docHeight = document.documentElement.scrollHeight - window.innerHeight;
    const pct = docHeight > 0 ? Math.min(100, (scrollTop / docHeight) * 100) : 0;
    if (progressBar) progressBar.style.width = `${pct.toFixed(2)}%`;
    if (header) header.classList.toggle("scrolled", scrollTop > 24);
  };

  window.addEventListener("scroll", updateScrollChrome, { passive: true });
  updateScrollChrome();

  /* ------------------------------------------------------------------------
     2. Scroll Reveal (IntersectionObserver)
     ------------------------------------------------------------------------ */
  const revealObserver = new IntersectionObserver(
    (entries) => {
      entries.forEach((entry) => {
        if (entry.isIntersecting) {
          entry.target.classList.add("in-view");
          revealObserver.unobserve(entry.target);
        }
      });
    },
    { threshold: 0.14, rootMargin: "0px 0px -40px 0px" }
  );

  document.querySelectorAll(".reveal").forEach((el) => revealObserver.observe(el));

  /* ------------------------------------------------------------------------
     3. Animated Number Counters ([data-count])
     ------------------------------------------------------------------------ */
  const animateCounter = (el) => {
    const target = parseFloat(el.dataset.count);
    const decimals = parseInt(el.dataset.decimals || "0", 10);
    const prefix = el.dataset.prefix || "";
    const suffix = el.dataset.suffix || "";
    const duration = 1400;

    if (prefersReduced) {
      el.textContent = `${prefix}${target.toFixed(decimals)}${suffix}`;
      return;
    }

    const start = performance.now();
    const tick = (now) => {
      const t = Math.min(1, (now - start) / duration);
      // Expo-out easing for crisp Apple finish
      const eased = t === 1 ? 1 : 1 - Math.pow(2, -10 * t);
      const val = target * eased;
      el.textContent = `${prefix}${val.toFixed(decimals)}${suffix}`;
      if (t < 1) {
        requestAnimationFrame(tick);
      } else {
        el.classList.add("pop");
      }
    };
    requestAnimationFrame(tick);
  };

  const counterObserver = new IntersectionObserver(
    (entries) => {
      entries.forEach((entry) => {
        if (entry.isIntersecting) {
          animateCounter(entry.target);
          counterObserver.unobserve(entry.target);
        }
      });
    },
    { threshold: 0.4 }
  );

  document.querySelectorAll("[data-count]").forEach((el) => counterObserver.observe(el));

  /* ------------------------------------------------------------------------
     4. Animated McNemar Bars ([data-width])
     ------------------------------------------------------------------------ */
  const barObserver = new IntersectionObserver(
    (entries) => {
      entries.forEach((entry) => {
        if (entry.isIntersecting) {
          const targetWidth = entry.target.dataset.width || "0%";
          requestAnimationFrame(() => {
            entry.target.style.width = targetWidth;
          });
          barObserver.unobserve(entry.target);
        }
      });
    },
    { threshold: 0.3 }
  );

  document.querySelectorAll("[data-width]").forEach((el) => barObserver.observe(el));

  /* ------------------------------------------------------------------------
     5. Titanium iPhone 3D Tilt + Specular Light Sheen + Gentle Scroll Parallax
     ------------------------------------------------------------------------ */
  const heroDevice = document.getElementById("heroDevice");
  if (heroDevice && !prefersReduced) {
    let targetRX = 0, targetRY = 0, currentRX = 0, currentRY = 0;
    let rafId = null;

    const lerpTilt = () => {
      currentRX += (targetRX - currentRX) * 0.12;
      currentRY += (targetRY - currentRY) * 0.12;
      heroDevice.style.setProperty("--rx", `${currentRX.toFixed(2)}deg`);
      heroDevice.style.setProperty("--ry", `${currentRY.toFixed(2)}deg`);
      if (Math.abs(targetRX - currentRX) > 0.03 || Math.abs(targetRY - currentRY) > 0.03) {
        rafId = requestAnimationFrame(lerpTilt);
      } else {
        rafId = null;
      }
    };

    const kick = () => {
      if (!rafId) rafId = requestAnimationFrame(lerpTilt);
    };

    heroDevice.addEventListener("pointermove", (e) => {
      heroDevice.classList.add("interacting");
      const rect = heroDevice.getBoundingClientRect();
      const x = (e.clientX - rect.left) / rect.width;
      const y = (e.clientY - rect.top) / rect.height;
      targetRY = (x - 0.5) * 18;
      targetRX = (0.5 - y) * 14;
      heroDevice.style.setProperty("--sx", `${(x * 100).toFixed(1)}%`);
      heroDevice.style.setProperty("--sy", `${(y * 100).toFixed(1)}%`);
      kick();
    });

    heroDevice.addEventListener("pointerleave", () => {
      heroDevice.classList.remove("interacting");
      targetRX = 0;
      targetRY = 0;
      heroDevice.style.setProperty("--sx", "50%");
      heroDevice.style.setProperty("--sy", "25%");
      kick();
    });
  }

  /* ------------------------------------------------------------------------
     6. Device Segmented Control with Spring Sliding Pill
     ------------------------------------------------------------------------ */
  const segWrap = document.querySelector(".seg-apple");
  const segButtons = Array.from(document.querySelectorAll(".seg-apple button"));
  const panes = {
    patient: document.getElementById("pane-patient"),
    gradcam: document.getElementById("pane-gradcam"),
    doctor: document.getElementById("pane-doctor"),
  };

  // Add pulsing radar ring inside every .scan-box
  document.querySelectorAll(".scan-box").forEach((box) => {
    if (!box.querySelector(".scan-pulse")) {
      const pulse = document.createElement("span");
      pulse.className = "scan-pulse";
      box.appendChild(pulse);
    }
  });

  if (segWrap && segButtons.length) {
    const thumb = document.createElement("div");
    thumb.className = "seg-thumb";
    segWrap.prepend(thumb);

    const activateTab = (idx) => {
      segButtons.forEach((btn, i) => btn.classList.toggle("active", i === idx));
      thumb.style.transform = `translateX(${idx * 100}%)`;
      const key = segButtons[idx].dataset.tab;
      Object.entries(panes).forEach(([k, pane]) => {
        if (!pane) return;
        if (k === key) {
          pane.classList.remove("hidden");
          // Re-trigger pane entrance animation
          pane.style.animation = "none";
          void pane.offsetWidth;
          pane.style.animation = "";
        } else {
          pane.classList.add("hidden");
        }
      });
    };

    segButtons.forEach((btn, idx) => {
      btn.addEventListener("click", () => activateTab(idx));
    });
    activateTab(0);
  }

  /* ------------------------------------------------------------------------
     7. Bento Card Cursor Spotlight
     ------------------------------------------------------------------------ */
  document.querySelectorAll(".bento-card").forEach((card) => {
    card.addEventListener("pointermove", (e) => {
      const rect = card.getBoundingClientRect();
      card.style.setProperty("--mx", `${((e.clientX - rect.left) / rect.width) * 100}%`);
      card.style.setProperty("--my", `${((e.clientY - rect.top) / rect.height) * 100}%`);
    });
  });

  /* ------------------------------------------------------------------------
     8. Magnetic Micro-Hover on Primary Pills
     ------------------------------------------------------------------------ */
  if (!prefersReduced) {
    document.querySelectorAll(".btn-pill, .nav-cta").forEach((btn) => {
      btn.addEventListener("pointermove", (e) => {
        const rect = btn.getBoundingClientRect();
        const dx = (e.clientX - (rect.left + rect.width / 2)) * 0.14;
        const dy = (e.clientY - (rect.top + rect.height / 2)) * 0.22;
        btn.style.transform = `translate(${dx.toFixed(1)}px, ${dy.toFixed(1)}px)`;
      });
      btn.addEventListener("pointerleave", () => {
        btn.style.transform = "";
      });
    });
  }

  /* ------------------------------------------------------------------------
     9. Sticky Split Story Synchronization
     ------------------------------------------------------------------------ */
  const storyData = {
    "1": {
      badge: "ADIM 01 • KALİTE DENETİMİ",
      title: "OpenCV Netlik & Işık Kontrolü",
      desc: "Bulanık, aşırı parlak veya düşük aydınlatmalı kareler modele ulaşmadan elenir; hasta tek dokunuşla yeniden çekime yönlendirilir.",
      mode: "mode-1",
      tag: "Netlik Uygun • Işık Dengeli",
    },
    "2": {
      badge: "ADIM 02 • ENSEMBLE DERİN ÖĞRENME",
      title: "EfficientNet-B2 + ConvNeXt-Tiny",
      desc: "v3 (0.45) ve v4 (0.55) mimarilerinin 4-yönlü TTA olasılık ortalaması, sıcaklık ölçekleme (T=1.5) ve Grad-CAM odak haritası üretilir.",
      mode: "mode-2",
      tag: "Ensemble %84.71 • ECE 0.0285",
    },
    "3": {
      badge: "ADIM 03 • KLİNİK FÜZYON",
      title: "Anamnez Skoru & Hekim Konsolu",
      desc: "Büyüme, kanama veya renk değişimi gibi semptomlar görüntü skoruyla birleşir; uzman hekim zaman içi farkları yan yana değerlendirir.",
      mode: "mode-3",
      tag: "Triyaj Füzyonu • MHRS Ön Raporu",
    },
  };

  const storySteps = Array.from(document.querySelectorAll(".story-step"));
  const badgeEl = document.getElementById("storyScreenBadge");
  const titleEl = document.getElementById("storyScreenTitle");
  const descEl = document.getElementById("storyScreenDesc");
  const stickyCard = document.querySelector(".story-sticky .bento-card");
  const stickyScan = document.querySelector(".story-sticky .scan-box");

  // Inject step progress bar into sticky card
  let stepDots = null;
  if (stickyCard && badgeEl) {
    stepDots = document.createElement("div");
    stepDots.className = "story-progress-dots";
    stepDots.innerHTML = `<span class="done"></span><span></span><span></span>`;
    stickyCard.insertBefore(stepDots, badgeEl);
  }

  let currentStory = "1";
  const setStoryStep = (stepKey) => {
    const info = storyData[stepKey];
    if (!info) return;
    currentStory = stepKey;

    storySteps.forEach((s) => s.classList.toggle("active-step", s.dataset.step === stepKey));

    if (stepDots) {
      const idx = parseInt(stepKey, 10);
      Array.from(stepDots.children).forEach((sp, i) => sp.classList.toggle("done", i < idx));
    }

    if (badgeEl && titleEl && descEl) {
      badgeEl.textContent = info.badge;
      titleEl.textContent = info.title;
      descEl.textContent = info.desc;
      [badgeEl, titleEl, descEl].forEach((el) => {
        el.classList.remove("swap-fade");
        void el.offsetWidth;
        el.classList.add("swap-fade");
      });
    }

    if (stickyScan) {
      stickyScan.classList.remove("mode-1", "mode-2", "mode-3");
      stickyScan.classList.add(info.mode);
      stickyScan.childNodes.forEach((node) => {
        if (node.nodeType === Node.TEXT_NODE) node.textContent = info.tag;
      });
    }
  };

  storySteps.forEach((step) => {
    step.addEventListener("click", () => setStoryStep(step.dataset.step));
  });

  if (storySteps.length) {
    const storyObserver = new IntersectionObserver(
      (entries) => {
        const visible = entries
          .filter((e) => e.isIntersecting)
          .sort((a, b) => b.intersectionRatio - a.intersectionRatio)[0];
        if (visible && visible.target.dataset.step !== currentStory) {
          setStoryStep(visible.target.dataset.step);
        }
      },
      { threshold: [0.35, 0.65], rootMargin: "-15% 0px -30% 0px" }
    );
    storySteps.forEach((s) => storyObserver.observe(s));
    setStoryStep("1");
  }

  /* ------------------------------------------------------------------------
     10. Dark Apple 13-Class Explorer with Dynamic F1 Bar & Risk Badge
     ------------------------------------------------------------------------ */
  const classes = [
    {
      code: "mel",
      name: "Melanom",
      f1: 0.6188,
      risk: "high",
      riskLabel: "Yüksek Öncelik",
      meta: "mel • Recall %58.03 • Ensemble F1: 0.6188",
      desc: "Asimetri, sınır düzensizliği ve renk değişimi açısından en yüksek klinik önceliğe sahip cilt lezyonu sınıfı.",
    },
    {
      code: "bcc",
      name: "Bazal Hücreli Karsinom",
      f1: 0.8293,
      risk: "high",
      riskLabel: "Yüksek Öncelik",
      meta: "bcc • Ensemble F1: 0.8293 • Malign Epitelyal Lezyon",
      desc: "Genellikle inci benzeri parlak nodül veya iyileşmeyen yara görünümünde ortaya çıkan yaygın cilt kanseri türü.",
    },
    {
      code: "akiec",
      name: "Aktinik Keratoz",
      f1: 0.7690,
      risk: "high",
      riskLabel: "Yüksek Öncelik",
      meta: "akiec • Ensemble F1: 0.7690 • Prekanseröz Bulgu",
      desc: "Kronik güneş hasarıyla ilişkili, zamanla skuamöz hücreli karsinoma dönüşme riski taşıyabilen kabuklu lezyonlar.",
    },
    {
      code: "bkl",
      name: "Benign Keratoz",
      f1: 0.7468,
      risk: "low",
      riskLabel: "Düşük Risk",
      meta: "bkl • Ensemble F1: 0.7468 • İyi Huylu Lezyon",
      desc: "Seboreik keratoz ve solar lentigo gibi iyi huylu, çoğu zaman pürüzlü veya pigmentli yüzeyli oluşumlar.",
    },
    {
      code: "nv",
      name: "Melanositik Nevüs",
      f1: 0.9160,
      risk: "low",
      riskLabel: "Düşük Risk",
      meta: "nv • Ensemble F1: 0.9160 • İyi Huylu Ben",
      desc: "Düzenli sınırlı ve homojen renkli klasik benler; zaman içindeki şekil/renk değişimleri anamnezle izlenir.",
    },
    {
      code: "df",
      name: "Dermatofibrom",
      f1: 0.7972,
      risk: "low",
      riskLabel: "Düşük Risk",
      meta: "df • Ensemble F1: 0.7972 • İyi Huylu Nodül",
      desc: "Genellikle sert, küçük ve kubbe şeklinde hissedilen iyi huylu bağ dokusu nodülleri.",
    },
    {
      code: "vasc",
      name: "Vasküler Lezyon",
      f1: 0.8403,
      risk: "medium",
      riskLabel: "Orta Öncelik",
      meta: "vasc • Ensemble F1: 0.8403 • Damarsal Bulgu",
      desc: "Hemanjiyom ve anjiyokeratom gibi kırmızı-mor tonlarda gözlemlenen damarsal kaynaklı lezyonlar.",
    },
    {
      code: "acne",
      name: "Akne",
      f1: 0.9072,
      risk: "low",
      riskLabel: "Düşük Risk",
      meta: "acne • Ensemble F1: 0.9072 • İnflamatuar Durum",
      desc: "Komedon, papül veya püstül görünümünde seyreden yaygın foliküler cilt inflamasyonu.",
    },
    {
      code: "eczema",
      name: "Egzama",
      f1: 0.8125,
      risk: "medium",
      riskLabel: "Orta Öncelik",
      meta: "eczema • Ensemble F1: 0.8125 • Dermatit",
      desc: "Kaşıntı, kızarıklık, kuruluk ve zaman zaman pullanma ile karakterize inflamatuar cilt tablosu.",
    },
    {
      code: "psoriasis",
      name: "Sedef (Psoriasis)",
      f1: 0.8064,
      risk: "medium",
      riskLabel: "Orta Öncelik",
      meta: "psoriasis • Ensemble F1: 0.8064 • Kronik Plak",
      desc: "Keskin sınırlı eritemli zemin üzerinde gümüşi kepeklenme ile seyreden kronik inflamatuar dermatit.",
    },
    {
      code: "infectious",
      name: "Enfeksiyöz Lezyon",
      f1: 0.8226,
      risk: "medium",
      riskLabel: "Orta Öncelik",
      meta: "infectious • Ensemble F1: 0.8226 • Mikrobiyal",
      desc: "Mantar, bakteriyel veya viral kaynaklı olabilen ve klinik muayene gerektiren cilt enfeksiyonları.",
    },
    {
      code: "warts",
      name: "Siğil (Verruka)",
      f1: 0.8780,
      risk: "low",
      riskLabel: "Düşük Risk",
      meta: "warts • Ensemble F1: 0.8780 • Viral Papül",
      desc: "Yüzeyi pürüzlü, sert ve genellikle iyi huylu epidermal büyümeler.",
    },
    {
      code: "scc",
      name: "Skuamöz Hücreli Karsinom",
      f1: 0.1860,
      risk: "high",
      riskLabel: "Yüksek Öncelik",
      meta: "scc • Hibrit v5 F1: 0.1860 • Yüksek Riskli Epitelyal Lezyon",
      desc: "PAD-UFES-20 akıllı telefon verisinden ayrılan skuamöz hücreli karsinom sınıfı; sınırlı örnek sayısı nedeniyle klinik değerlendirme esastır.",
    },
    {
      code: "rosacea",
      name: "Rozasea (Gül Hastalığı)",
      f1: 0.8000,
      risk: "low",
      riskLabel: "Düşük Risk",
      meta: "rosacea • Hibrit v5 F1: 0.8000 • Recall %92.86",
      desc: "Yüz merkezli kızarıklık ve hassasiyetle seyreden kronik rozasea tablosu.",
    },
    {
      code: "bullous",
      name: "Büllöz Lezyon",
      f1: 0.8070,
      risk: "medium",
      riskLabel: "Orta Öncelik",
      meta: "bullous • Hibrit v5 F1: 0.8070 • Su Toplamalı Bulgu",
      desc: "İçi sıvı dolu kabarcıklarla seyreden büllöz cilt reaksiyonları; yaygınlaşmada erken hekim kontrolü önerilir.",
    },
    {
      code: "drug_eruption",
      name: "İlaç Erüpsiyonu",
      f1: 0.7119,
      risk: "medium",
      riskLabel: "Orta Öncelik",
      meta: "drug_eruption • Hibrit v5 F1: 0.7119 • İlaç Reaksiyonu",
      desc: "Sistemik ilaç kullanımı sonrası ortaya çıkabilen döküntü ve kızarıklıklar.",
    },
    {
      code: "bites",
      name: "Böcek Isırığı / Paraziter",
      f1: 0.7339,
      risk: "low",
      riskLabel: "Düşük Risk",
      meta: "bites • Hibrit v5 F1: 0.7339 • Akut Tahriş",
      desc: "Böcek ısırığı veya paraziter hassasiyet kaynaklı kızarık/kabartılı cilt bulguları.",
    },
    {
      code: "vitiligo",
      name: "Vitiligo",
      f1: 0.9390,
      risk: "low",
      riskLabel: "Düşük Risk",
      meta: "vitiligo • Hibrit v5 F1: 0.9390 • Pigment Kaybı",
      desc: "Ciltte iyi sınırlı renk açılmasıyla seyreden vitiligo; normal cilt sınıfından ayrıştırılarak %93.90 F1'e ulaşıldı.",
    },
    {
      code: "normal",
      name: "Sağlıklı Cilt",
      f1: 0.9853,
      risk: "low",
      riskLabel: "Düşük Risk",
      meta: "normal • Ensemble F1: 0.9853 • Kontrol Sınıfı",
      desc: "Görünür bir dermatolojik anomali veya lezyon bulgusu içermeyen referans cilt görüntüleri.",
    },
  ];

  const pillsWrap = document.getElementById("classPills");
  const clsMeta = document.getElementById("clsMeta");
  const clsTitle = document.getElementById("clsTitle");
  const clsDesc = document.getElementById("clsDesc");

  let f1Fill = null;
  let f1Val = null;
  let riskBadge = null;

  if (clsDesc && clsDesc.parentElement) {
    const extra = document.createElement("div");
    extra.className = "cls-extra";
    extra.innerHTML = `
      <div class="cls-bar-wrap">
        <div class="cls-bar-label">
          <span>Ensemble (v3+v4) Test F1 Başarımı</span>
          <strong id="clsF1Text">0.0000</strong>
        </div>
        <div class="cls-bar-track">
          <div class="cls-bar-fill" id="clsF1Fill"></div>
        </div>
      </div>
      <span class="risk-badge" id="clsRiskBadge"></span>
    `;
    clsDesc.parentElement.appendChild(extra);
    f1Fill = document.getElementById("clsF1Fill");
    f1Val = document.getElementById("clsF1Text");
    riskBadge = document.getElementById("clsRiskBadge");
  }

  const selectClass = (item, btn) => {
    document.querySelectorAll(".cls-pill").forEach((p) => p.classList.remove("active"));
    if (btn) btn.classList.add("active");

    if (clsMeta && clsTitle && clsDesc) {
      clsMeta.textContent = item.meta;
      clsTitle.textContent = item.name;
      clsDesc.textContent = item.desc;
      [clsMeta, clsTitle, clsDesc].forEach((el) => {
        el.classList.remove("swap-fade");
        void el.offsetWidth;
        el.classList.add("swap-fade");
      });
    }

    if (f1Fill && f1Val) {
      f1Val.textContent = item.f1.toFixed(4);
      f1Fill.style.width = `${(item.f1 * 100).toFixed(1)}%`;
    }

    if (riskBadge) {
      riskBadge.className = `risk-badge risk-${item.risk}`;
      riskBadge.textContent = item.riskLabel;
    }
  };

  if (pillsWrap) {
    classes.forEach((item, idx) => {
      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = "cls-pill";
      btn.textContent = item.name;
      btn.addEventListener("click", () => selectClass(item, btn));
      pillsWrap.appendChild(btn);
      if (idx === 0) selectClass(item, btn);
    });
  }
})();

/* --------------------------------------------------------------------------
   11. UI Showcase Theme Toggle (Aydınlık / Koyu)
   -------------------------------------------------------------------------- */
(() => {
  const showcase = document.getElementById("uiShowcase");
  const buttons = document.querySelectorAll("[data-preview-theme]");
  if (!showcase || !buttons.length) return;

  buttons.forEach((btn) => {
    btn.addEventListener("click", () => {
      const mode = btn.dataset.previewTheme;
      showcase.dataset.theme = mode;
      buttons.forEach((b) => b.classList.toggle("active", b === btn));
    });
  });
})();
