// Progressive enhancement for every page: sound, swipe tabs, background form posts and toasts.
// Everything here is optional: without this script the pages still work as plain HTML forms and links.
(() => {
  const KEYS = { music: "beanbrawl.music", sfx: "beanbrawl.sfx", volume: "beanbrawl.volume" };
  const setting = {
    music: () => localStorage.getItem(KEYS.music) === "on",
    sfx: () => localStorage.getItem(KEYS.sfx) === "on",
    volume: () => Number(localStorage.getItem(KEYS.volume) ?? 70) / 100,
  };
  let audio = null;
  let buses = null;
  let noiseBuffer = null;

  function context() {
    if (!audio) {
      audio = new AudioContext();
      const master = audio.createGain();
      const limiter = audio.createDynamicsCompressor();
      master.connect(limiter).connect(audio.destination);
      const sfx = audio.createGain();
      const music = audio.createGain();
      music.gain.value = 0.5;
      sfx.connect(master);
      music.connect(master);
      buses = { master, sfx, music };
      noiseBuffer = audio.createBuffer(1, audio.sampleRate * 2, audio.sampleRate);
      const data = noiseBuffer.getChannelData(0);
      for (let i = 0; i < data.length; i++) data[i] = Math.random() * 2 - 1;
      applyVolume();
    }
    if (audio.state === "suspended") audio.resume();
    return audio;
  }

  // Squared so the slider feels even to the ear
  function applyVolume() {
    if (buses) buses.master.gain.setTargetAtTime(setting.volume() ** 2, audio.currentTime, 0.05);
  }

  // One oscillator note at an absolute time, optionally through a filter
  function voice({ type = "sine", freq, to = freq, at, length, gain = 0.3, attack = 0.01, filter, q = 1, out = buses.sfx }) {
    const osc = audio.createOscillator();
    const amp = audio.createGain();
    osc.type = type;
    osc.frequency.setValueAtTime(freq, at);
    if (to !== freq) osc.frequency.exponentialRampToValueAtTime(to, at + length);
    amp.gain.setValueAtTime(0.0001, at);
    amp.gain.exponentialRampToValueAtTime(gain, at + attack);
    amp.gain.exponentialRampToValueAtTime(0.0001, at + length);
    let chain = osc;
    if (filter) {
      const shape = audio.createBiquadFilter();
      shape.type = filter.type;
      shape.frequency.setValueAtTime(filter.freq, at);
      shape.Q.value = q;
      chain = chain.connect(shape);
    }
    chain.connect(amp).connect(out);
    osc.start(at);
    osc.stop(at + length + 0.05);
  }

  // A burst of filtered noise: drums, crowd, whooshes
  function hiss({ at, length, gain = 0.25, type = "bandpass", from = 1000, to = from, q = 1, attack = 0.005, out = buses.sfx }) {
    const source = audio.createBufferSource();
    const shape = audio.createBiquadFilter();
    const amp = audio.createGain();
    source.buffer = noiseBuffer;
    shape.type = type;
    shape.Q.value = q;
    shape.frequency.setValueAtTime(from, at);
    if (to !== from) shape.frequency.exponentialRampToValueAtTime(to, at + length * 0.6);
    amp.gain.setValueAtTime(0.0001, at);
    amp.gain.exponentialRampToValueAtTime(gain, at + attack);
    amp.gain.exponentialRampToValueAtTime(0.0001, at + length);
    source.connect(shape).connect(amp).connect(out);
    source.start(at, Math.random() * 1.5, length + 0.05);
  }

  const now = () => audio.currentTime;

  const bell = (at) => {
    voice({ freq: 1318, at, length: 1.4, gain: 0.22 });
    voice({ freq: 2637, at, length: 0.8, gain: 0.08 });
    voice({ freq: 3520, at, length: 0.4, gain: 0.04 });
  };

  const snareHit = (at, gain) => {
    hiss({ at, length: 0.16, gain, type: "highpass", from: 1800 });
    voice({ type: "triangle", freq: 200, to: 140, at, length: 0.08, gain: gain * 0.5 });
  };

  const claps = (at, length, count) => {
    for (let i = 0; i < count; i++) hiss({ at: at + Math.random() * length, length: 0.05, gain: 0.12 + Math.random() * 0.1, from: 1200 + Math.random() * 1200, q: 1.5 });
  };

  const sounds = {
    bell: () => bell(now()),
    final: () => [0, 0.35, 0.7].forEach((offset) => bell(now() + offset)),
    ping: () => voice({ type: "triangle", freq: 880, to: 1320, at: now(), length: 0.25, gain: 0.18 }),
    green: () => [523, 659, 784].forEach((freq, i) => voice({ type: "triangle", freq, at: now() + i * 0.09, length: 0.3, gain: 0.16 })),
    buzzer: () => {
      voice({ type: "sawtooth", freq: 110, to: 82, at: now(), length: 0.7, gain: 0.2 });
      voice({ type: "square", freq: 116, to: 87, at: now(), length: 0.7, gain: 0.06 });
    },
    // Detuned voices gliding down through a vowel-like filter: the crowd's "ooooh"
    ooh: () => {
      const at = now() + 0.25;
      for (let i = 0; i < 7; i++) {
        const freq = 170 + Math.random() * 110;
        voice({ type: "sawtooth", freq, to: freq * 0.78, at: at + Math.random() * 0.12, length: 1.7, gain: 0.1, attack: 0.3, filter: { type: "bandpass", freq: 620 }, q: 3 });
      }
      hiss({ at, length: 1.4, gain: 0.12, from: 700, q: 2, attack: 0.3 });
    },
    cheer: () => {
      const at = now();
      hiss({ at, length: 2.4, gain: 0.45, from: 600, to: 1500, attack: 0.15 });
      hiss({ at: at + 0.15, length: 2, gain: 0.25, from: 1000, to: 2600, attack: 0.2 });
      claps(at + 0.1, 2, 26);
      voice({ freq: 1900, to: 2700, at: at + 0.3, length: 0.35, gain: 0.05 });
      voice({ freq: 2100, to: 2900, at: at + 0.75, length: 0.4, gain: 0.04 });
    },
    whoosh: () => hiss({ at: now(), length: 0.5, gain: 0.4, from: 300, to: 3000, attack: 0.15 }),
    roar: () => {
      hiss({ at: now(), length: 2.6, gain: 0.5, from: 500, to: 1400, attack: 0.5 });
      hiss({ at: now() + 0.2, length: 2.2, gain: 0.2, from: 900, to: 2600, attack: 0.4 });
      claps(now() + 0.3, 2.4, 34);
    },
    slam: () => {
      voice({ freq: 140, to: 40, at: now(), length: 0.45, gain: 0.5 });
      hiss({ at: now(), length: 0.3, gain: 0.2, from: 200, to: 900 });
    },
    // Snare hits that speed up and swell, ending on a crash
    drumroll: () => {
      const start = now();
      const length = 3.1;
      for (let t = 0; t < length; ) {
        const progress = t / length;
        snareHit(start + t, 0.04 + progress * 0.22);
        t += 0.11 - progress * 0.075;
      }
      hiss({ at: start + length, length: 2.2, gain: 0.3, type: "highpass", from: 5000, attack: 0.002 });
      voice({ freq: 110, to: 45, at: start + length, length: 0.6, gain: 0.5 });
    },
  };

  function play(name) {
    if (!setting.sfx() || !sounds[name]) return;
    try { context(); sounds[name](); } catch { /* audio is a nicety, never an error */ }
  }

  let typedUntil = 0;
  // Soft key clicks for streamed text, skipped while the last burst is still clicking
  function typing(chars) {
    if (!setting.sfx() || chars <= 0) return;
    try {
      context();
      if (now() < typedUntil) return;
      const clicks = Math.min(6, Math.ceil(chars / 10));
      for (let i = 0; i < clicks; i++) {
        hiss({ at: now() + i * 0.05 + Math.random() * 0.02, length: 0.03, gain: 0.04 + Math.random() * 0.03, from: 2400 + Math.random() * 2600, q: 2 });
      }
      typedUntil = now() + clicks * 0.05;
    } catch { /* audio is a nicety, never an error */ }
  }

  // A step sequencer that plays a mood: "fight", "tension", "vote" or "none"
  const soundtrack = (() => {
    const CHORDS = [[57, 60, 64], [53, 57, 60], [48, 52, 55], [55, 59, 62]];
    const hz = (midi) => 440 * 2 ** ((midi - 69) / 12);
    let wanted = { mood: "none", level: 0 };
    let timer = null;
    let step = 0;
    let nextAt = 0;
    let silentUntil = 0;

    const out = () => buses.music;
    const kick = (at, gain) => voice({ freq: 150, to: 42, at, length: 0.32, gain, out: out() });
    const snare = (at, gain) => {
      hiss({ at, length: 0.15, gain, type: "highpass", from: 1700, out: out() });
      voice({ type: "triangle", freq: 190, to: 140, at, length: 0.08, gain: gain * 0.6, out: out() });
    };
    const hat = (at, gain, open = false) => hiss({ at, length: open ? 0.18 : 0.035, gain, type: "highpass", from: 7500, out: out() });
    const bass = (at, midi, length, gain) => voice({ type: "sawtooth", freq: hz(midi), at, length, gain, filter: { type: "lowpass", freq: 520 }, q: 4, out: out() });
    const pad = (at, chord, length, gain) => chord.forEach((midi) => voice({ type: "triangle", freq: hz(midi), at, length, gain, attack: Math.min(0.4, length / 3), out: out() }));
    const pluck = (at, midi, gain) => voice({ type: "square", freq: hz(midi), at, length: 0.14, gain, filter: { type: "lowpass", freq: 2200 }, out: out() });

    const patterns = {
      fight(s, bar, at, beat, level) {
        const chord = CHORDS[bar % 4];
        if (s % 4 === 0 || (level > 0 && s === 14)) kick(at, 0.85);
        if (s === 4 || s === 12) snare(at, 0.22);
        if (s % 4 === 2) hat(at, 0.08, level > 0 && s === 14);
        else if (level > 0) hat(at, 0.03);
        if ([0, 3, 6, 8, 10, 11, 14].includes(s)) bass(at, chord[0] - 24 + (s === 10 ? 12 : 0), beat * 1.6, 0.16);
        if (s === 0 || s === 6) pad(at, chord.map((n) => n + 12), beat * 1.2, 0.03);
        if (level > 1) pluck(at, chord[s % 3] + 24, s % 2 ? 0.018 : 0.03);
      },
      tension(s, bar, at, beat) {
        const chord = CHORDS[bar % 2 === 0 ? 0 : 1];
        if (s === 0) kick(at, 0.8);
        if (s === 3) kick(at, 0.5);
        if (s % 4 === 0) hat(at, 0.035);
        if (s === 0) voice({ type: "sawtooth", freq: hz(chord[0] - 24), at, length: beat * 16, gain: 0.08, attack: 0.6, filter: { type: "lowpass", freq: 260 }, q: 6, out: out() });
        if (s === 8 && bar % 2 === 1) voice({ type: "sine", freq: hz(chord[2] + 12), to: hz(chord[2] + 11), at, length: beat * 8, gain: 0.03, attack: 0.5, out: out() });
      },
      vote(s, bar, at, beat) {
        const chord = CHORDS[bar % 4];
        if (s === 0 || s === 10) kick(at, 0.5);
        if (s === 4 || s === 12) snare(at, 0.1);
        if (s % 4 === 2) hat(at, 0.04);
        if (s === 0) pad(at, chord, beat * 16, 0.04);
        if ([0, 6, 8, 14].includes(s)) pluck(at, chord[Math.floor(Math.random() * 3)] + 12, 0.035);
      },
    };
    const tempo = { fight: 112, tension: 72, vote: 88 };

    function tick() {
      const { mood, level } = wanted;
      const beat = 60 / (tempo[mood] + (mood === "fight" ? level * 10 : 0)) / 4;
      if (nextAt < now()) nextAt = now() + 0.05;
      while (nextAt < now() + 0.15) {
        if (nextAt >= silentUntil) patterns[mood](step % 16, Math.floor(step / 16), nextAt, beat, level);
        step++;
        nextAt += beat;
      }
    }

    function stop() {
      clearInterval(timer);
      timer = null;
    }

    function refresh() {
      const playable = setting.music() && wanted.mood in patterns && !document.hidden;
      if (!playable) return stop();
      try {
        context();
        if (!timer) {
          step = 0;
          nextAt = 0;
          timer = setInterval(tick, 25);
        }
      } catch { /* audio is a nicety, never an error */ }
    }

    // Background tabs throttle timers to once a second, which would turn the beat into a stutter
    document.addEventListener("visibilitychange", refresh);

    return {
      set(mood, level = 0) {
        wanted = { mood, level };
        refresh();
      },
      cut(seconds) {
        if (audio) silentUntil = now() + seconds;
      },
      refresh,
    };
  })();

  function setUpMixer() {
    const button = document.querySelector(".sfx");
    const panel = document.getElementById("mixer");
    if (!button || !panel) return;
    const musicSwitch = panel.querySelector("#mix-music");
    const sfxSwitch = panel.querySelector("#mix-sfx");
    const volume = panel.querySelector("#mix-volume");
    const render = () => {
      const on = setting.music() || setting.sfx();
      button.querySelector("span").textContent = on ? "🔊" : "🔇";
      button.classList.toggle("on", on);
      musicSwitch.checked = setting.music();
      sfxSwitch.checked = setting.sfx();
      volume.value = String(Math.round(setting.volume() * 100));
    };
    button.hidden = false;
    render();
    musicSwitch.addEventListener("change", () => {
      localStorage.setItem(KEYS.music, musicSwitch.checked ? "on" : "off");
      render();
      soundtrack.refresh();
    });
    sfxSwitch.addEventListener("change", () => {
      localStorage.setItem(KEYS.sfx, sfxSwitch.checked ? "on" : "off");
      render();
      play("ping");
    });
    volume.addEventListener("input", () => {
      localStorage.setItem(KEYS.volume, volume.value);
      applyVolume();
    });
    volume.addEventListener("change", () => play("ping"));
  }

  function toast(text, kind = "") {
    const element = document.createElement("div");
    element.className = "toast " + kind;
    element.setAttribute("role", "status");
    element.textContent = text;
    document.body.append(element);
    setTimeout(() => element.remove(), 3600);
  }

  // Scrolls a swipe container sideways to one of its panels, without moving the page
  function follow(containerId, panelId) {
    const box = document.getElementById(containerId);
    const panel = document.getElementById(panelId);
    if (!box || !panel || box.scrollWidth <= box.clientWidth) return;
    box.scrollTo({ left: panel.offsetLeft - box.offsetLeft, behavior: "smooth" });
  }

  function markVisibleTab(box) {
    const tabs = document.querySelectorAll(`.snap-tabs[data-for="${box.id}"] a`);
    if (!tabs.length) return;
    const index = Math.round(box.scrollLeft / Math.max(1, box.clientWidth));
    tabs.forEach((tab, i) => tab.setAttribute("aria-current", String(i === index)));
  }

  function setUpSwipeTabs() {
    document.addEventListener("click", (event) => {
      const tab = event.target.closest(".snap-tabs a");
      if (!tab) return;
      const box = document.getElementById(tab.parentElement.dataset.for);
      if (!box || box.scrollWidth <= box.clientWidth) return;
      event.preventDefault();
      follow(box.id, tab.getAttribute("href").slice(1));
    });
    document.addEventListener("scroll", (event) => {
      if (event.target instanceof Element && event.target.classList.contains("snap")) markVisibleTab(event.target);
    }, true);
    document.querySelectorAll(".snap").forEach(markVisibleTab);
  }

  // data-enhance="stay": post in the background and let the live stream redraw the page.
  // data-enhance="swap": post, then swap in the new <main>, so the click still counts as a gesture for sound.
  function setUpForms() {
    document.addEventListener("submit", async (event) => {
      const form = event.target;
      const mode = form.dataset.enhance;
      if (!mode) return;
      event.preventDefault();
      const submitter = event.submitter;
      // Read the form before disabling its buttons: a disabled button no longer counts as the submitter
      const body = new URLSearchParams(new FormData(form, submitter));
      form.querySelectorAll("button").forEach((button) => (button.disabled = true));
      try { context(); } catch { /* audio is a nicety, never an error */ }
      try {
        const response = await fetch(form.action, {
          method: "POST",
          body,
          redirect: mode === "stay" ? "manual" : "follow",
        });
        if (response.type !== "opaqueredirect" && !response.ok) throw new Error(String(response.status));
        if (submitter?.dataset.toast) toast(submitter.dataset.toast);
        if (mode === "swap") {
          const next = new DOMParser().parseFromString(await response.text(), "text/html");
          document.querySelector("main").replaceWith(next.querySelector("main"));
          onPageReady();
        }
      } catch {
        form.querySelectorAll("button").forEach((button) => (button.disabled = false));
        toast("That didn't go through. Reload and try again.", "bad");
      }
    });
  }

  function onPageReady() {
    if (document.querySelector(".intro")) {
      play("slam");
      setTimeout(() => play("bell"), 1500);
      document.querySelector(".intro").addEventListener("click", (event) => event.currentTarget.remove());
    }
    if (document.querySelector(".vote-form")) soundtrack.set("vote");
    if (document.querySelector("main.revealed")) {
      soundtrack.set("none");
      play("drumroll");
      setTimeout(() => play("whoosh"), 1200);
      setTimeout(() => play("whoosh"), 2100);
      setTimeout(() => play("roar"), 3200);
    }
  }

  // One-time messages and the intro come in the query string; drop them so a reload doesn't replay them
  function cleanUrl() {
    const url = new URL(location.href);
    if (!url.searchParams.has("intro") && !url.searchParams.has("notice")) return;
    url.searchParams.delete("intro");
    url.searchParams.delete("notice");
    history.replaceState(null, "", url.pathname + url.search + url.hash);
  }

  // Browsers hold audio until the first gesture on the page
  const wake = () => { audio?.resume(); soundtrack.refresh(); };
  document.addEventListener("pointerdown", wake, { once: true });
  document.addEventListener("keydown", wake, { once: true });
  window.brawl = { play, typing, mood: soundtrack.set, cut: soundtrack.cut, follow, toast };
  setUpMixer();
  setUpSwipeTabs();
  setUpForms();
  onPageReady();
  cleanUrl();
})();
