// Animation & smooth-scroll orchestration:
// - Lenis: smooth wheel/touch scrolling synced with GSAP ticker
// - GSAP + ScrollTrigger: word-by-word heading reveals on scroll
// - Motion: spring card entrances and tactile Liquid Glass hover lift

let lenisInstance = null;
let tickerCallback = null;
let gsapContext = null;
let modalGsapContext = null;
let motionCleanups = [];
let dockCompactCallback = null;
let lastScrollY = 0;
let dockCompactState = false;
let nativeScrollBound = false;

function handleScrollPosition(y) {
  const scrollY = Math.max(0, Number(y) || 0);
  let nextCompact = dockCompactState;
  if (scrollY < 32) {
    nextCompact = false;
  } else if (scrollY > lastScrollY + 8) {
    nextCompact = true;
  } else if (scrollY < lastScrollY - 10) {
    nextCompact = false;
  }
  lastScrollY = scrollY;
  if (nextCompact !== dockCompactState) {
    dockCompactState = nextCompact;
    dockCompactCallback?.(dockCompactState);
  }
}

export function setDockScrollObserver(callback) {
  dockCompactCallback = callback;
  if (!nativeScrollBound) {
    nativeScrollBound = true;
    window.addEventListener(
      "scroll",
      () => {
        handleScrollPosition(window.scrollY || document.documentElement.scrollTop || 0);
      },
      { passive: true }
    );
  }
}

export function resetDockCompact() {
  lastScrollY = 0;
  dockCompactState = false;
  dockCompactCallback?.(false);
}

function prefersReducedMotion() {
  return Boolean(window.matchMedia?.("(prefers-reduced-motion: reduce)").matches);
}

export function initSmoothScroll() {
  const gsap = window.gsap;
  const ScrollTrigger = window.ScrollTrigger;
  const Lenis = window.Lenis;

  if (gsap && ScrollTrigger) {
    gsap.registerPlugin(ScrollTrigger);
  }

  if (prefersReducedMotion() || !Lenis || lenisInstance) {
    return lenisInstance;
  }

  lenisInstance = new Lenis({
    autoRaf: false,
    lerp: 0.1,
    smoothWheel: true,
    wheelMultiplier: 0.95,
    touchMultiplier: 1.35,
  });

  lenisInstance.on("scroll", (e) => {
    if (ScrollTrigger) ScrollTrigger.update();
    handleScrollPosition(e?.scroll ?? window.scrollY ?? 0);
  });

  if (gsap) {
    tickerCallback = (time) => {
      lenisInstance?.raf(time * 1000);
    };
    gsap.ticker.add(tickerCallback);
    gsap.ticker.lagSmoothing(0);
  } else {
    const loop = (t) => {
      lenisInstance?.raf(t);
      requestAnimationFrame(loop);
    };
    requestAnimationFrame(loop);
  }

  return lenisInstance;
}

export function setModalScrollLock(isLocked) {
  if (!lenisInstance) return;
  if (isLocked) lenisInstance.stop();
  else lenisInstance.start();
}

export function smoothScrollToTop() {
  if (lenisInstance) {
    lenisInstance.scrollTo(0, { immediate: true });
  } else {
    window.scrollTo({ top: 0, behavior: "auto" });
  }
  resetDockCompact();
}

function splitHeadingIntoWords(el) {
  if (!el || el.dataset.wordsSplit === "true") {
    return el ? Array.from(el.querySelectorAll(".word-span")) : [];
  }
  const rawText = (el.textContent || "").trim();
  if (!rawText) return [];

  el.setAttribute("aria-label", rawText);
  el.dataset.wordsSplit = "true";
  const words = rawText.split(/\s+/);
  el.innerHTML = words
    .map(
      (word) =>
        `<span class="word-mask" aria-hidden="true"><span class="word-span">${word
          .replace(/&/g, "&amp;")
          .replace(/</g, "&lt;")
          .replace(/>/g, "&gt;")}</span></span>`
    )
    .join(" ");

  return Array.from(el.querySelectorAll(".word-span"));
}

function cleanupMotionListeners() {
  for (const stop of motionCleanups) {
    try {
      stop();
    } catch {
      // Ignore already detached node cleanups
    }
  }
  motionCleanups = [];
}

function attachLiquidSpecularHover(el, Motion) {
  const onPointerMove = (evt) => {
    const rect = el.getBoundingClientRect();
    if (!rect.width || !rect.height) return;
    const mx = ((evt.clientX - rect.left) / rect.width) * 100;
    const my = ((evt.clientY - rect.top) / rect.height) * 100;
    el.style.setProperty("--mx", `${mx.toFixed(1)}%`);
    el.style.setProperty("--my", `${my.toFixed(1)}%`);
  };
  el.addEventListener("pointermove", onPointerMove, { passive: true });
  motionCleanups.push(() => el.removeEventListener("pointermove", onPointerMove));

  if (Motion?.hover && Motion?.animate && !prefersReducedMotion()) {
    const stopHover = Motion.hover(el, (target) => {
      Motion.animate(
        target,
        { y: -3, scale: 1.008 },
        { type: "spring", stiffness: 360, damping: 24 }
      );
      return () => {
        Motion.animate(
          target,
          { y: 0, scale: 1 },
          { type: "spring", stiffness: 320, damping: 26 }
        );
      };
    });
    if (typeof stopHover === "function") {
      motionCleanups.push(stopHover);
    }
  }
}

export function mountPageAnimations(container, { animateEntrances = true } = {}) {
  if (!container) return;

  if (gsapContext) {
    gsapContext.revert();
    gsapContext = null;
  }
  cleanupMotionListeners();

  const reduced = prefersReducedMotion();
  const gsap = window.gsap;
  const ScrollTrigger = window.ScrollTrigger;
  const Motion = window.Motion;

  // 1. GSAP + ScrollTrigger word-by-word heading reveal
  const headings = Array.from(container.querySelectorAll("[data-word-reveal]"));
  if (!reduced && gsap && ScrollTrigger && headings.length > 0) {
    gsapContext = gsap.context(() => {
      for (const heading of headings) {
        const wordSpans = splitHeadingIntoWords(heading);
        if (wordSpans.length === 0) continue;

        if (!animateEntrances) {
          gsap.set(wordSpans, { yPercent: 0, opacity: 1 });
          continue;
        }

        gsap.fromTo(
          wordSpans,
          { yPercent: 115, opacity: 0 },
          {
            yPercent: 0,
            opacity: 1,
            duration: 0.54,
            stagger: 0.055,
            ease: "power3.out",
            clearProps: "transform",
            scrollTrigger: {
              trigger: heading,
              start: "top 96%",
              once: true,
            },
          }
        );
      }
    }, container);
  }

  // 2. Motion card enter animations + hover spring physics
  const cards = Array.from(container.querySelectorAll("[data-motion-card]"));
  cards.forEach((card, index) => {
    attachLiquidSpecularHover(card, Motion);

    if (reduced || !animateEntrances || !Motion?.animate || !Motion?.inView) {
      return;
    }

    const delay = Math.min(index, 6) * 0.045;
    const stopInView = Motion.inView(
      card,
      (el) => {
        Motion.animate(
          el,
          { opacity: [0.01, 1], y: [20, 0], scale: [0.985, 1] },
          { type: "spring", duration: 0.55, bounce: 0.14, delay }
        );
      },
      { amount: "some" }
    );
    if (typeof stopInView === "function") {
      motionCleanups.push(stopInView);
    }
  });

  if (ScrollTrigger) {
    requestAnimationFrame(() => ScrollTrigger.refresh());
  }
}

export function mountModalAnimations(modalRoot) {
  if (modalGsapContext) {
    modalGsapContext.revert();
    modalGsapContext = null;
  }
  if (!modalRoot) return;

  const panel = modalRoot.querySelector(".sheet-panel, .dialog-panel");
  if (!panel) return;

  const reduced = prefersReducedMotion();
  const Motion = window.Motion;
  const gsap = window.gsap;

  if (!reduced && Motion?.animate) {
    Motion.animate(
      panel,
      { opacity: [0, 1], y: [24, 0], scale: [0.98, 1] },
      { type: "spring", duration: 0.42, bounce: 0.12 }
    );
  }

  const title = panel.querySelector("[data-word-reveal]");
  if (!reduced && gsap && title) {
    modalGsapContext = gsap.context(() => {
      const words = splitHeadingIntoWords(title);
      if (words.length > 0) {
        gsap.fromTo(
          words,
          { yPercent: 110, opacity: 0 },
          { yPercent: 0, opacity: 1, duration: 0.42, stagger: 0.045, ease: "power3.out", clearProps: "transform" }
        );
      }
    }, panel);
  }
}

export function getAnimationStackInfo() {
  return {
    gsap: Boolean(window.gsap),
    scrollTrigger: Boolean(window.ScrollTrigger),
    motion: Boolean(window.Motion?.animate && window.Motion?.inView && window.Motion?.hover),
    lenis: Boolean(lenisInstance || window.Lenis),
  };
}
