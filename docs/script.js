(() => {
  const SHOTS = [
    {
      src: "assets/classic-dashboard.png",
      alt: "Actual DriveDeck Classic dark cyan dashboard rendered from Jetpack Compose with Silk Waves visualizer and Classic Arc speedometer",
      caption:
        "Real Classic dark layout (1280×720) — Silk Waves visualizer, Classic Arc speedometer, trip telemetry, left sidebar, and Quick Apps shelf.",
    },
    {
      src: "assets/sport-theme.png",
      alt: "Actual DriveDeck Sport GT crimson theme rendered from Jetpack Compose with Analog Dial speedometer and Radial Bars visualizer",
      caption:
        "Real Sport GT theme (1280×720) — crimson accents, bottom navigation rail, Analog Dial speedometer on the left, and Radial Bars visualizer.",
    },
    {
      src: "assets/riviera-theme.png",
      alt: "Actual DriveDeck Riviera EV emerald theme rendered from Jetpack Compose with Twin Arc speedometer and Starlight Dots visualizer",
      caption:
        "Real Riviera EV theme (1280×720) — emerald mint accents, right sidebar, Starlight Dots visualizer, and Twin Arc speedometer.",
    },
    {
      src: "assets/amber-theme.png",
      alt: "Actual DriveDeck Amber Deck theme rendered from Jetpack Compose with Segmented speedometer and Prism RGB visualizer",
      caption:
        "Real Amber Deck theme (1280×720) — warm instrument amber accents, bottom bar, Prism RGB visualizer, and Segmented speedometer.",
    },
    {
      src: "assets/app-settings.png",
      alt: "Actual DriveDeck App Settings overlay showing Brightness Mode, high-contrast switches, and Sidebar Settings",
      caption:
        "Real App Settings (1280×720) — Brightness Mode, updated high-contrast OFF-state toggle switches, and independent Sidebar Settings.",
    },
    {
      src: "assets/night-clock.png",
      alt: "Actual DriveDeck Night Clock overlay rendered from Jetpack Compose showing time, speed, weather, and dimmed track",
      caption:
        "Real Night Clock (1280×720) — glare-free obsidian clock face with live speed, weather condition, location, and dimmed track line.",
    },
  ];

  const THEMES = {
    classic:
      "<strong>Classic</strong> — Cyan accent · Left sidebar · Balanced hero player and curved arc speedometer (Light, Dark & Auto sunset).",
    sport:
      "<strong>Sport GT</strong> — Crimson accent · Dial left · High-contrast carbon palette tuned for analog-style driving focus.",
    riviera:
      "<strong>Riviera EV</strong> — Emerald mint accent · Right sidebar · Clean, modern electric-cockpit palette with soft card contrast.",
    amber:
      "<strong>Amber Deck</strong> — Instrument gold accent · Bottom bar · Warm classic dashboard glow designed for comfortable night driving.",
    nordic:
      "<strong>Nordic</strong> — Electric indigo accent · Wide strip · Minimalist graphite aesthetic with generous breathing room.",
    titanium:
      "<strong>Titanium</strong> — Brushed steel blue accent · Speed left · Crisp metallic contrast for sharp daytime legibility.",
  };

  let activeShotIndex = 0;

  const mainImg = document.getElementById("main-shot-img");
  const shotCaption = document.getElementById("shot-caption");
  const shotTabs = document.querySelectorAll(".shot-tab");
  const galleryCards = document.querySelectorAll(".gallery-card");
  const shotFrame = document.getElementById("shot-frame");
  const zoomBtn = document.getElementById("zoom-btn");

  const lightbox = document.getElementById("lightbox");
  const lightboxImg = document.getElementById("lightbox-img");
  const lightboxCaption = document.getElementById("lightbox-caption");
  const lightboxClose = document.getElementById("lightbox-close");

  function setActiveShot(index) {
    const safeIndex = ((index % SHOTS.length) + SHOTS.length) % SHOTS.length;
    activeShotIndex = safeIndex;
    const shot = SHOTS[safeIndex];

    shotTabs.forEach((tab) => {
      const selected = Number(tab.dataset.shot) === safeIndex;
      tab.classList.toggle("is-active", selected);
      tab.setAttribute("aria-selected", String(selected));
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
      }, 110);
    }
    if (shotCaption) {
      shotCaption.textContent = shot.caption;
    }
  }

  shotTabs.forEach((tab) => {
    tab.addEventListener("click", () => setActiveShot(Number(tab.dataset.shot)));
  });
  galleryCards.forEach((card) => {
    card.addEventListener("click", () => {
      setActiveShot(Number(card.dataset.shot));
      document.getElementById("screenshots")?.scrollIntoView({ behavior: "smooth", block: "nearest" });
    });
  });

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
      setActiveShot(activeShotIndex + 1);
    } else if (event.key === "ArrowLeft") {
      setActiveShot(activeShotIndex - 1);
    }
  });
  zoomBtn?.addEventListener("click", (event) => {
    event.stopPropagation();
    openLightbox();
  });
  lightboxClose?.addEventListener("click", closeLightbox);
  lightbox?.addEventListener("click", (event) => {
    if (event.target === lightbox) closeLightbox();
  });
  document.addEventListener("keydown", (event) => {
    if (lightbox && !lightbox.hidden) {
      if (event.key === "Escape") closeLightbox();
      if (event.key === "ArrowRight") {
        setActiveShot(activeShotIndex + 1);
        openLightbox();
      }
      if (event.key === "ArrowLeft") {
        setActiveShot(activeShotIndex - 1);
        openLightbox();
      }
    }
  });

  // Live 6-Theme Preview Switcher
  const themePills = document.querySelectorAll("[data-set-theme]");
  const themeDesc = document.getElementById("theme-desc");
  themePills.forEach((pill) => {
    pill.addEventListener("click", () => {
      const theme = pill.dataset.setTheme || "classic";
      document.documentElement.dataset.theme = theme;
      themePills.forEach((el) => el.classList.toggle("is-active", el === pill));
      if (themeDesc && THEMES[theme]) {
        themeDesc.innerHTML = THEMES[theme];
      }
    });
  });

  // Copy GitHub Repo URL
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
    }, 2200);
  }

  copyBtn?.addEventListener("click", async () => {
    const url = "https://github.com/Adrianmix/drivedeck";
    try {
      await navigator.clipboard.writeText(url);
      showToast("GitHub link copied");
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
      { threshold: 0.12 },
    );
    revealItems.forEach((item) => observer.observe(item));
  } else {
    revealItems.forEach((item) => item.classList.add("is-visible"));
  }
})();
