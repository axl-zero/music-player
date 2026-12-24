const APK_URL =
  "https://github.com/axl-zero/music-player/releases/download/v2.1-beta/koda-v2.1-beta-universal.apk";
const REPO_URL = "https://github.com/axl-zero/music-player";

const PLATFORMS = [
  {
    id: "android",
    name: "Android",
    selectValue: "Android",
    available: true,
    statusLabel: "Disponible · Beta v2.1",
    summary:
      "APK universal firmado para pruebas beta (2.58 MB). Compatible con Android 7.0 o superior (arm64-v8a y armeabi-v7a).",
    actionLabel: "Descargar APK (2.58 MB)",
    actionHref: APK_URL,
  },
  {
    id: "ios",
    name: "Apple (iOS)",
    selectValue: "Apple (iOS)",
    available: false,
    statusLabel: "Próximamente",
    summary:
      "Koda nació primero para Android. Aún no existe instalador nativo para iPhone o iPad, pero puedes pedirlo en el formulario de opiniones.",
    actionLabel: "Pedir versión para iOS",
    actionHref: "#opiniones",
  },
  {
    id: "windows",
    name: "Windows",
    selectValue: "Windows",
    available: false,
    statusLabel: "Próximamente",
    summary:
      "No hay ejecutable nativo para Windows todavía. Si quieres probar Koda hoy en tu teléfono Android, descarga el APK o copia este enlace.",
    actionLabel: "Copiar enlace para Android",
    actionType: "copy-link",
  },
  {
    id: "macos",
    name: "macOS",
    selectValue: "macOS",
    available: false,
    statusLabel: "Próximamente",
    summary:
      "No hay app nativa para Mac todavía. Puedes explorar las capturas reales aquí mismo o votar por macOS en el formulario.",
    actionLabel: "Pedir versión para macOS",
    actionHref: "#opiniones",
  },
  {
    id: "linux",
    name: "Linux",
    selectValue: "Linux",
    available: false,
    statusLabel: "Próximamente",
    summary:
      "Aún no existe paquete para escritorio Linux. Mientras tanto, el código fuente de Koda para Android está abierto en GitHub.",
    actionLabel: "Ver código en GitHub",
    actionHref: REPO_URL,
    external: true,
  },
];

const SCREENS = [
  {
    id: "reproductor",
    label: "Reproductor",
    img: "./assets/reproductor.png",
    title: "Reproductor con onda interactiva",
    desc: "Toca o arrastra sobre las 44 barras de onda para saltar a cualquier segundo. Incluye tiempo restante, botón central amplio y acceso rápido a letras, cola y temporizador.",
    points: [
      "Portada redondeada con aura ambiental suave.",
      "Controles reales de aleatorio, repetición y pausa en segundo plano.",
      "Temporizador de apagado integrado para escuchar antes de dormir.",
    ],
  },
  {
    id: "letras",
    label: "Letras",
    img: "./assets/letras.png",
    title: "Letras sincronizadas estilo editorial",
    desc: "Alineadas a la izquierda con el verso activo en grande para leer cómodo mientras escuchas. También permite cargar tus propios archivos .lrc locales.",
    points: [
      "Botón Aa para alternar entre texto normal y grande.",
      "Consulta a LRCLIB bajo demanda según tu red (solo Wi-Fi, datos o local).",
      "Funciona sin conexión con archivos .lrc.",
    ],
  },
  {
    id: "cola",
    label: "Cola",
    img: "./assets/cola.png",
    title: "Cola de reproducción con controles a mano",
    desc: "Ve qué canción sigue, salta a cualquier pista y activa aleatorio, repetición o temporizador desde los tres botones inferiores.",
    points: [
      "Sincronizada en vivo con Reproducir a continuación y Añadir a la cola.",
      "Diseño pensado para manejar con un solo pulgar.",
    ],
  },
  {
    id: "biblioteca",
    label: "Biblioteca",
    img: "./assets/biblioteca.png",
    title: "Biblioteca rápida y mini reproductor",
    desc: "Toda tu música local organizada con buscador instantáneo, menú rápido por canción y un mini reproductor flotante con barra de progreso real.",
    points: [
      "Caché local en Room DB para abrir rápido incluso con muchas canciones.",
      "Corazón de favorito directo en el mini reproductor.",
      "Secciones internas para favoritas, álbumes, artistas, playlists e historial.",
    ],
  },
  {
    id: "albumes",
    label: "Álbumes",
    img: "./assets/albumes.png",
    title: "Álbumes en grilla de dos columnas",
    desc: "Explora tus discos visualmente con conteo de canciones y acceso inmediato a cada colección.",
    points: [
      "Portadas redondeadas con respaldo vectorial limpio.",
      "Navegación atrás natural con gesto o botón del sistema.",
    ],
  },
  {
    id: "playlists",
    label: "Playlists",
    img: "./assets/playlists.png",
    title: "Playlists creadas en tu teléfono",
    desc: "Crea, edita, elimina y reordena tus listas personales sin necesitar cuenta ni internet.",
    points: [
      "Guardadas de forma persistente en tu dispositivo.",
      "Botones gemelos para reproducir en orden o aleatorio.",
    ],
  },
  {
    id: "radar",
    label: "Radar",
    img: "./assets/radar.png",
    title: "Radar Musical bajo demanda",
    desc: "Reconoce lo que suena cerca con un toque. El micrófono permanece apagado hasta que pulsas el botón.",
    points: [
      "Soporta AudD (con tu API key local) y conector abierto AcoustID.",
      "No se solicita permiso de micrófono al abrir la app.",
    ],
  },
  {
    id: "ajustes",
    label: "Ajustes",
    img: "./assets/ajustes.png",
    title: "Control real sobre ahorro y apariencia",
    desc: "Activa tema oscuro OLED o claro, define la duración mínima de pista, crossfade suave, red para letras y limpieza de caché.",
    points: [
      "Detección automática de Wi-Fi, datos móviles o modo sin conexión.",
      "Soporte para colores dinámicos en Android 12+.",
    ],
  },
  {
    id: "splash",
    label: "Arranque",
    img: "./assets/splash.png",
    title: "Splash OLED instantáneo",
    desc: "Sin pantalla blanca al abrir. Koda arranca sobre obsidiana profunda con el emblema Onda Coda.",
    points: [
      "Tiempo real medido en Huawei P20 lite: 1.3 a 1.6 segundos en Release.",
      "Peso total del APK universal beta: 2.58 MB.",
    ],
  },
];

function detectOS() {
  const ua = (navigator.userAgent || "").toLowerCase();
  const platformHint = (
    navigator.userAgentData?.platform ||
    navigator.platform ||
    ""
  ).toLowerCase();
  const isTouchMac = platformHint.includes("mac") && navigator.maxTouchPoints > 1;

  if (ua.includes("android")) return "android";
  if (isTouchMac || /iphone|ipad|ipod/.test(ua)) return "ios";
  if (platformHint.includes("win") || ua.includes("windows")) return "windows";
  if (platformHint.includes("mac") || ua.includes("mac os")) return "macos";
  if (platformHint.includes("linux") || ua.includes("linux") || ua.includes("x11")) {
    return "linux";
  }
  return "android";
}

function showToast(message) {
  const toast = document.getElementById("toast");
  toast.textContent = message;
  toast.hidden = false;
  clearTimeout(showToast.timer);
  showToast.timer = setTimeout(() => {
    toast.hidden = true;
  }, 2600);
}

async function copyText(text, okMsg) {
  try {
    await navigator.clipboard.writeText(text);
    showToast(okMsg);
  } catch {
    showToast("No se pudo copiar automáticamente");
  }
}

const detectedId = detectOS();
let selectedOsId = detectedId;
let selectedRating = 5;

function initHero() {
  const info = PLATFORMS.find((p) => p.id === detectedId) || PLATFORMS[0];
  const label = document.getElementById("detected-label");
  const dot = document.getElementById("detected-dot");
  const primaryCta = document.getElementById("primary-cta");
  const quickNote = document.getElementById("os-quick-note");
  const osSelect = document.getElementById("fb-os");

  label.textContent = `Sistema detectado: ${info.name}`;
  osSelect.value = info.selectValue;

  if (info.available) {
    dot.classList.remove("upcoming");
    primaryCta.textContent = "Descargar APK para Android (2.58 MB)";
    primaryCta.href = APK_URL;
    quickNote.hidden = true;
  } else {
    dot.classList.add("upcoming");
    primaryCta.textContent = "Descargar APK (solo Android)";
    primaryCta.href = APK_URL;
    quickNote.hidden = false;
    quickNote.textContent = `Estás en ${info.name}. Esta beta es solo para Android por ahora; puedes descargar el APK para pasarlo a tu celular o enviarte el enlace por WhatsApp.`;
  }

  document.getElementById("share-btn").addEventListener("click", async () => {
    const shareUrl = window.location.href;
    if (navigator.share) {
      try {
        await navigator.share({
          title: "Koda — Reproductor de música local",
          text: "Prueba Koda v2.1 Beta (2.58 MB) para Android y cuéntame cómo te funciona.",
          url: shareUrl,
        });
        return;
      } catch {
        // Usuario canceló compartir
      }
    }
    copyText(shareUrl, "Enlace copiado para compartir");
  });
}

function initGallery() {
  const tabStrip = document.getElementById("gallery-tabs");
  const img = document.getElementById("showcase-img");
  const title = document.getElementById("showcase-title");
  const desc = document.getElementById("showcase-desc");
  const points = document.getElementById("showcase-points");

  function renderScreen(screen) {
    img.src = screen.img;
    img.alt = screen.title;
    title.textContent = screen.title;
    desc.textContent = screen.desc;
    points.innerHTML = "";
    screen.points.forEach((pt) => {
      const li = document.createElement("li");
      li.textContent = pt;
      points.appendChild(li);
    });
    tabStrip.querySelectorAll(".tab-btn").forEach((btn) => {
      btn.setAttribute("aria-selected", btn.dataset.id === screen.id ? "true" : "false");
    });
  }

  SCREENS.forEach((screen, idx) => {
    const btn = document.createElement("button");
    btn.type = "button";
    btn.className = "tab-btn";
    btn.role = "tab";
    btn.dataset.id = screen.id;
    btn.textContent = screen.label;
    btn.setAttribute("aria-selected", idx === 0 ? "true" : "false");
    btn.addEventListener("click", () => renderScreen(screen));
    tabStrip.appendChild(btn);
  });

  renderScreen(SCREENS[0]);

  // Precarga silenciosa del resto de capturas para cambios instantáneos
  SCREENS.slice(1).forEach((s) => {
    const pre = new Image();
    pre.src = s.img;
  });
}

function initPlatforms() {
  const grid = document.getElementById("os-grid");
  const detail = document.getElementById("os-detail");

  function renderDetail(os) {
    detail.innerHTML = "";
    const textWrap = document.createElement("div");
    const h3 = document.createElement("h3");
    h3.textContent = `${os.name} — ${os.statusLabel}`;
    const p = document.createElement("p");
    p.textContent = os.summary;
    textWrap.append(h3, p);

    let actionEl;
    if (os.actionType === "copy-link") {
      actionEl = document.createElement("button");
      actionEl.type = "button";
      actionEl.className = "btn btn-secondary";
      actionEl.textContent = os.actionLabel;
      actionEl.addEventListener("click", () =>
        copyText(window.location.href, "Enlace copiado para abrir en tu Android")
      );
    } else {
      actionEl = document.createElement("a");
      actionEl.className = os.available ? "btn btn-primary" : "btn btn-secondary";
      actionEl.href = os.actionHref;
      actionEl.textContent = os.actionLabel;
      if (os.external) {
        actionEl.target = "_blank";
        actionEl.rel = "noreferrer";
      }
      if (!os.available && os.actionHref === "#opiniones") {
        actionEl.addEventListener("click", () => {
          document.getElementById("fb-os").value = os.selectValue;
        });
      }
    }

    detail.append(textWrap, actionEl);
  }

  function selectOs(osId) {
    selectedOsId = osId;
    grid.querySelectorAll(".os-card").forEach((card) => {
      card.classList.toggle("selected", card.dataset.os === osId);
    });
    const os = PLATFORMS.find((item) => item.id === osId) || PLATFORMS[0];
    renderDetail(os);
  }

  PLATFORMS.forEach((os) => {
    const card = document.createElement("button");
    card.type = "button";
    card.className = "os-card";
    card.dataset.os = os.id;
    card.role = "listitem";

    const name = document.createElement("span");
    name.className = "os-card-name";
    name.textContent = os.name;

    const status = document.createElement("span");
    status.className = os.available ? "os-card-status ready" : "os-card-status";
    status.textContent = os.available ? "Disponible" : "Próximamente";

    card.append(name, status);

    if (os.id === detectedId) {
      const tag = document.createElement("span");
      tag.className = "os-card-tag";
      tag.textContent = "Tu equipo";
      card.appendChild(tag);
    }

    card.addEventListener("click", () => selectOs(os.id));
    grid.appendChild(card);
  });

  selectOs(selectedOsId);
}

function initFeedback() {
  const stars = document.querySelectorAll(".star-btn");
  const ratingText = document.getElementById("rating-text");
  const form = document.getElementById("feedback-form");
  const hint = document.getElementById("form-hint");

  function updateStars(val) {
    selectedRating = val;
    stars.forEach((btn) => {
      btn.classList.toggle("active", Number(btn.dataset.value) <= val);
    });
    ratingText.textContent = `${val} / 5`;
  }

  stars.forEach((btn) => {
    btn.addEventListener("click", () => updateStars(Number(btn.dataset.value)));
  });

  function buildSummary() {
    const name = document.getElementById("fb-name").value.trim() || "Tester anónimo";
    const os = document.getElementById("fb-os").value;
    const message = document.getElementById("fb-message").value.trim();
    return {
      name,
      os,
      message,
      text: `Opinión sobre Koda v2.1 Beta\nNombre: ${name}\nSistema: ${os}\nCalificación: ${selectedRating}/5\n\n${message}`,
    };
  }

  document.getElementById("copy-whatsapp-btn").addEventListener("click", () => {
    const summary = buildSummary();
    if (!summary.message) {
      hint.textContent = "Escribe primero un breve comentario antes de copiar.";
      document.getElementById("fb-message").focus();
      return;
    }
    copyText(summary.text, "Resumen copiado. Pégalo en WhatsApp");
    hint.textContent = "Resumen listo en tu portapapeles.";
  });

  form.addEventListener("submit", (e) => {
    e.preventDefault();
    const summary = buildSummary();
    if (!summary.message) return;
    const title = encodeURIComponent(`[Beta ${summary.os}] ${selectedRating}/5 — ${summary.name}`);
    const body = encodeURIComponent(summary.text);
    const issueUrl = `${REPO_URL}/issues/new?title=${title}&body=${body}`;
    window.open(issueUrl, "_blank", "noopener,noreferrer");
    hint.textContent = "Se abrió GitHub para enviar tu opinión.";
  });
}

initHero();
initGallery();
initPlatforms();
initFeedback();
