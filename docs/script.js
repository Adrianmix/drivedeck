(() => {
  const SHOTS = [
    {
      src: "assets/classic-dashboard.png",
      theme: "classic",
      label: "CLASSIC DARK · ARC & SILK WAVES",
      alt: "DriveDeck v3.45 Classic dark dashboard with Silk Waves visualizer, Classic Arc speedometer, Music rail icon, and Quick Apps shelf",
      caption: "Classic dark layout (v3.45) — Silk Waves visualizer, Classic Arc speedometer, built-in Music rail icon, trip telemetry, and Quick Apps shelf.",
    },
    {
      src: "assets/dashboard-clock.png",
      theme: "classic",
      label: "DASHBOARD CLOCK · FLIP RETRO",
      alt: "DriveDeck v3.45 Dashboard Clock mode showing unclipped Flip Retro tiles, weather, and date in uniform theme colors",
      caption: "New Dashboard Clock mode (v3.45) — tap the speedometer to switch the whole panel to Flip Retro with weather & date, styled uniformly to your active theme.",
    },
    {
      src: "assets/night-clock.png",
      theme: "classic",
      label: "3-ZONE NIGHT CLOCK · BORDERLESS",
      alt: "DriveDeck v3.45 3-zone Night Clock with borderless left media control box and right turn-by-turn navigation box",
      caption: "3-zone Night Clock (v3.45) — glare-free obsidian display with borderless dimmed media box on the left, live telemetry, and display-only turn-by-turn on the right.",
    },
    {
      src: "assets/music-panel.png",
      theme: "classic",
      label: "BUILT-IN MUSIC · 2-PANE USB",
      alt: "DriveDeck v3.45 two-pane built-in DriveDeck Music panel with mini player, USB drive indicators, and song list",
      caption: "Two-pane DriveDeck Music panel — compact mini player, search, Play All / Shuffle icons, USB drive filter button, and crisp song list.",
    },
    {
      src: "assets/app-settings.png",
      theme: "classic",
      label: "APP SETTINGS · THEMES & CLOCKS",
      alt: "DriveDeck v3.45 App Settings Themes tab showing 6 cockpit theme previews and Night Clock styles",
      caption: "App Settings → Themes (v3.45) — live miniature previews of all 6 cockpit layouts, Night Clock, and the independent Dashboard Clock face picker.",
    },
    {
      src: "assets/about-page.png",
      theme: "classic",
      label: "ABOUT PAGE · LIVE SPECS & QR",
      alt: "DriveDeck v3.45 redesigned About page with 2-column hero, live Device and Status readout, Update Checker, and Quick Links",
      caption: "Redesigned About page (v3.45) — 2-column hero card, live Device & Status panel, auto-update toggle, phone-scannable QR modal, and release highlights.",
    },
    {
      src: "assets/sport-theme.png",
      theme: "sport",
      label: "SPORT GT · CRIMSON DIAL",
      alt: "DriveDeck v3.45 Sport GT crimson theme with Analog Dial speedometer, Radial Bars visualizer, and bottom rail",
      caption: "Sport GT theme (v3.45) — high-contrast crimson accents, dial-left layout, Radial Bars visualizer, and bottom navigation rail.",
    },
    {
      src: "assets/riviera-theme.png",
      theme: "riviera",
      label: "RIVIERA EV · EMERALD DUAL ARC",
      alt: "DriveDeck v3.45 Riviera EV emerald theme with Horizon Dual speedometer, Spectrum Dots visualizer, and right sidebar",
      caption: "Riviera EV theme (v3.45) — emerald mint accents, right sidebar, Spectrum Dots visualizer, and Horizon Dual speedometer.",
    },
    {
      src: "assets/amber-theme.png",
      theme: "amber",
      label: "AMBER DECK · LED & PRISM",
      alt: "DriveDeck v3.45 Amber Deck gold theme with Segmented LED speedometer, Prism RGB visualizer, and bottom bar",
      caption: "Amber Deck theme (v3.45) — warm instrument gold accents, bottom bar, Prism RGB visualizer, and Segmented LED speedometer.",
    },
  ];

  const THEMES = {
    classic: "<strong>Classic</strong> — Cyan accent · Left sidebar · Balanced hero player and curved arc speedometer (Light, Dark &amp; Auto sunset).",
    sport: "<strong>Sport GT</strong> — Crimson accent · Dial left · High-contrast carbon palette tuned for analog-style driving focus.",
    riviera: "<strong>Riviera EV</strong> — Emerald mint accent · Right sidebar · Clean electric-cockpit palette with crisp card contrast.",
    amber: "<strong>Amber Deck</strong> — Instrument gold accent · Bottom bar · Warm classic dashboard glow engineered for comfortable night driving.",
    nordic: "<strong>Nordic</strong> — Electric indigo accent · Wide strip · Minimalist graphite aesthetic with generous breathing room.",
    titanium: "<strong>Titanium</strong> — Brushed steel blue accent · Speed left · Crisp metallic contrast for razor-sharp daytime legibility.",
  };

  let activeShotIndex = 0;

  const mainImg = document.getElementById("main-shot-img");
  const shotCaption = document.getElementById("shot-caption");
  const shotCounter = document.getElementById("shot-counter");
  const bezelLabel = document.getElementById("bezel-label");
  const shotTabs = document.querySelectorAll(".screen-tab");
  const galleryCards = document.querySelectorAll(".gallery-card");
  const shotFrame = document.getElementById("shot-frame");
  const prevShotBtn = document.getElementById("prev-shot-btn");
  const nextShotBtn = document.getElementById("next-shot-btn");
  const zoomBtn = document.getElementById("zoom-btn");
  const bezel = document.getElementById("headunit-bezel");

  const lightbox = document.getElementById("lightbox");
  const lightboxImg = document.getElementById("lightbox-img");
  const lightboxCaption = document.getElementById("lightbox-caption");
  const lightboxClose = document.getElementById("lightbox-close");
  const lightboxPrev = document.getElementById("lightbox-prev");
  const lightboxNext = document.getElementById("lightbox-next");

  function setActiveTheme(theme) {
    const safeTheme = THEMES[theme] ? theme : "classic";
    document.documentElement.dataset.theme = safeTheme;
    document.querySelectorAll("[data-set-theme]").forEach((el) => {
      el.classList.toggle("is-active", el.dataset.setTheme === safeTheme);
    });
    const themeDesc = document.getElementById("theme-desc");
    if (themeDesc && THEMES[safeTheme]) {
      themeDesc.innerHTML = THEMES[safeTheme];
    }
  }

  function formatCounter(idx) {
    return `${String(idx + 1).padStart(2, "0")} / ${String(SHOTS.length).padStart(2, "0")}`;
  }

  function setActiveShot(index, syncTheme = false) {
    const safeIndex = ((index % SHOTS.length) + SHOTS.length) % SHOTS.length;
    activeShotIndex = safeIndex;
    const shot = SHOTS[safeIndex];

    shotTabs.forEach((tab) => {
      const selected = Number(tab.dataset.shot) === safeIndex;
      tab.classList.toggle("is-active", selected);
      tab.setAttribute("aria-selected", String(selected));
      if (selected) {
        tab.scrollIntoView({ behavior: "smooth", inline: "center", block: "nearest" });
      }
    });

    galleryCards.forEach((card) => {
      card.classList.toggle("is-active", Number(card.dataset.shot) === safeIndex);
    });

    if (mainImg) {
      mainImg.classList.add("is-fading");
      window.setTimeout(() => {
        mainImg.src = shot.src;
        mainImg.alt = shot.alt;
        mainImg.classList.remove("is-fading");
      }, 120);
    }

    if (shotCaption) shotCaption.textContent = shot.caption;
    if (shotCounter) shotCounter.textContent = formatCounter(safeIndex);
    if (bezelLabel) bezelLabel.textContent = shot.label;
    if (syncTheme && shot.theme) setActiveTheme(shot.theme);

    if (lightbox && !lightbox.hidden && lightboxImg && lightboxCaption) {
      lightboxImg.src = shot.src;
      lightboxImg.alt = shot.alt;
      lightboxCaption.textContent = shot.caption;
    }
  }

  shotTabs.forEach((tab) => {
    tab.addEventListener("click", () => setActiveShot(Number(tab.dataset.shot), true));
  });

  galleryCards.forEach((card) => {
    card.addEventListener("click", () => {
      setActiveShot(Number(card.dataset.shot), true);
      document.getElementById("stage")?.scrollIntoView({ behavior: "smooth", block: "center" });
    });
  });

  document.querySelectorAll("[data-open-shot]").forEach((el) => {
    const trigger = () => {
      setActiveShot(Number(el.dataset.openShot), false);
      openLightbox();
    };
    el.addEventListener("click", trigger);
    el.addEventListener("keydown", (event) => {
      if (event.key === "Enter" || event.key === " ") {
        event.preventDefault();
        trigger();
      }
    });
  });

  prevShotBtn?.addEventListener("click", (event) => {
    event.stopPropagation();
    setActiveShot(activeShotIndex - 1, true);
  });

  nextShotBtn?.addEventListener("click", (event) => {
    event.stopPropagation();
    setActiveShot(activeShotIndex + 1, true);
  });

  // Subtle 3D head-unit bezel tilt on desktop pointers
  if (bezel && window.matchMedia("(pointer: fine)").matches) {
    const wrap = bezel.parentElement;
    wrap?.addEventListener("pointermove", (event) => {
      const rect = bezel.getBoundingClientRect();
      const px = (event.clientX - rect.left) / rect.width - 0.5;
      const py = (event.clientY - rect.top) / rect.height - 0.5;
      bezel.style.transform = `rotateX(${(-py * 3.2).toFixed(2)}deg) rotateY(${(px * 3.6).toFixed(2)}deg)`;
    });
    wrap?.addEventListener("pointerleave", () => {
      bezel.style.transform = "rotateX(0deg) rotateY(0deg)";
    });
  }

  // Bento card cursor spotlight glow
  document.querySelectorAll(".bento-card").forEach((card) => {
    card.addEventListener("pointermove", (event) => {
      const rect = card.getBoundingClientRect();
      const x = ((event.clientX - rect.left) / rect.width) * 100;
      const y = ((event.clientY - rect.top) / rect.height) * 100;
      card.style.setProperty("--mx", `${x.toFixed(1)}%`);
      card.style.setProperty("--my", `${y.toFixed(1)}%`);
    });
  });

  // Lightbox
  function openLightbox() {
    const shot = SHOTS[activeShotIndex];
    if (!lightbox || !lightboxImg || !lightboxCaption) return;
    lightboxImg.src = shot.src;
    lightboxImg.alt = shot.alt;
    lightboxCaption.textContent = shot.caption;
    lightbox.hidden = false;
    document.body.style.overflow = "hidden";
    lightboxClose?.focus();
  }

  function closeLightbox() {
    if (!lightbox) return;
    lightbox.hidden = true;
    document.body.style.overflow = "";
  }

  shotFrame?.addEventListener("click", openLightbox);
  shotFrame?.addEventListener("keydown", (event) => {
    if (event.key === "Enter" || event.key === " ") {
      event.preventDefault();
      openLightbox();
    } else if (event.key === "ArrowRight") {
      setActiveShot(activeShotIndex + 1, true);
    } else if (event.key === "ArrowLeft") {
      setActiveShot(activeShotIndex - 1, true);
    }
  });
  zoomBtn?.addEventListener("click", (event) => {
    event.stopPropagation();
    openLightbox();
  });
  lightboxClose?.addEventListener("click", closeLightbox);
  lightboxPrev?.addEventListener("click", () => setActiveShot(activeShotIndex - 1, true));
  lightboxNext?.addEventListener("click", () => setActiveShot(activeShotIndex + 1, true));
  lightbox?.addEventListener("click", (event) => {
    if (event.target === lightbox) closeLightbox();
  });

  document.addEventListener("keydown", (event) => {
    if (!lightbox || lightbox.hidden) return;
    if (event.key === "Escape") closeLightbox();
    if (event.key === "ArrowRight") setActiveShot(activeShotIndex + 1, true);
    if (event.key === "ArrowLeft") setActiveShot(activeShotIndex - 1, true);
  });

  // Live 6-Theme Switcher (nav dots + studio cards)
  document.querySelectorAll("[data-set-theme]").forEach((el) => {
    el.addEventListener("click", () => {
      setActiveTheme(el.dataset.setTheme || "classic");
    });
  });

  // Copy Repo URL
  const copyBtn = document.getElementById("copy-repo-btn");
  const toast = document.getElementById("toast");
  let toastTimer = null;

  function showToast(message) {
    if (!toast) return;
    toast.textContent = message;
    toast.hidden = false;
    window.clearTimeout(toastTimer);
    toastTimer = window.setTimeout(() => {
      toast.hidden = true;
    }, 2400);
  }

  copyBtn?.addEventListener("click", async () => {
    const url = "https://github.com/Adrianmix/drivedeck";
    try {
      await navigator.clipboard.writeText(url);
      showToast("GitHub repository link copied");
    } catch {
      showToast(url);
    }
  });

  // Scroll Reveal
  const revealItems = document.querySelectorAll(".reveal");
  if ("IntersectionObserver" in window) {
    const observer = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) {
            entry.target.classList.add("is-visible");
            observer.unobserve(entry.target);
          }
        });
      },
      { threshold: 0.1 },
    );
    revealItems.forEach((item) => observer.observe(item));
  } else {
    revealItems.forEach((item) => item.classList.add("is-visible"));
  }
})();
