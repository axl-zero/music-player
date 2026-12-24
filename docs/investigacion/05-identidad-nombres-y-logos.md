# 05 — Identidad de Marca: 5 Nombres Originales y 5 Conceptos de Logo

> **Objetivo:** reemplazar el genérico *"Music Player AI"* (que sobrepromete IA) por una identidad **premium, memorable, honesta y propia** al nivel de Spotify, Apple Music o Poweramp.

---

## 1. Cinco nombres originales (y el porqué de cada uno)

| # | Nombre | Pronunciación / Vibe | Por qué funciona |
| :-: | :--- | :--- | :--- |
| **1** | **Sonora** *(o **Sonora Lab**)* | *so-NO-ra* · Limpio, cálido, editorial (estilo Apple Music) | En español evoca sonido pleno, resonancia y calidad de estudio; corto, fácil de recordar, suena natural tanto en español como en inglés y encaja perfecto con una app rápida y elegante. |
| **2** | **Koda** | *KO-da* · Minimalista, técnico, moderno (estilo Notion / Arc) | Deriva de *coda* (el cierre musical memorable de una obra). Con **K** adquiere identidad digital/dev propia, es de 4 letras (ideal en iconos y notificaciones) y funciona globalmente. |
| **3** | **Aurelia Audio** *(o **Aurel**)* | *au-REL* · Sofisticado, audiófilo, atemporal | Remite a *áureo* (proporción armónica) y *aural* (lo auditivo). Posiciona la app en la liga de reproductores finos (EQ real, ReplayGain, OLED) sin sonar a "app genérica de Play Store". |
| **4** | **Pulso** *(o **Pulso Audio**)* | *PUL-so* · Enérgico, rítmico, directo (estilo Spotify) | Hace referencia tanto al **ritmo/tempo (BPM)** de la música como al **radar acústico** tipo Shazam (un pulso que detecta la canción). Muy fiel a tu identidad hispanohablante y 100 % honesto. |
| **5** | **Vekto** *(o **Vekto Sound**)* | *VEK-to* · Futurista, veloz, ingeniero (estilo Linear / Warp) | Inspirado en *vector* (formas de onda, precisión matemática y velocidad nativa). Transmite que es un motor ligero, rápido y construido con rigor de ingeniería (Kotlin + Rust). |

> **Mi recomendación favorita:** **`Koda`** (minimalista, global, icónico en 4 letras) o **`Pulso`** (identidad en español con doble sentido: ritmo + radar estilo Shazam).

---

## 2. Cinco sugerencias de logo (Adaptive Icon Android + Material You monocromático)

Cada concepto está diseñado para **funcionar a 16 dp (notificación), 48 dp (launcher), 512 px (store) y versión monocromática** (`themed icon` Android 13+):

### Logo 1 — *«Onda Coda»* (ideal para **Koda** / **Sonora**)
- **Geometría:** una letra geométrica simplificada formada por **3 barras de onda inclinadas** que se cierran en una **curva limpia de vinilo/reproducción** (`play`).
- **Paleta:** fondo obsidiana (`#0B0D14`) con trazo degradado sutil **esmeralda `#22C55E` → cian `#22D3EE`**.
- **Por qué destaca:** reconoce en 1 segundo que es música *y* movimiento, sin usar la nota musical genérica.

### Logo 2 — *«Radar de Pulso»* (ideal para **Pulso**)
- **Geometría:** **dos anillos concéntricos abiertos** (como señal de radar/Shazam) rodeando un **triángulo `Play` redondeado** en el centro.
- **Paleta:** fondo índigo profundo (`#111327`) con acento **verde pulso `#22C55E`** o **cian `#06B6D4`**.
- **Por qué destaca:** comunica al instante **reproductor + reconocimiento de canciones** en un símbolo limpio y simétrico.

### Logo 3 — *«Ecualizador Vivo»* (ideal para **Aurel** / **Sonora**)
- **Geometría:** **5 barras verticales de esquinas totalmente redondeadas** (cápsulas) con alturas asimétricas armónicas (`35% - 80% - 100% - 65% - 40%`), formando una silueta sutil de **montaña/ola sonora**.
- **Paleta:** fondo negro OLED (`#05070B`) + barras en **blanco cálido `#F8FAFC`** con la barra central en **acento dinámico (cian o violeta)**.
- **Por qué destaca:** ultra-minimalista, elegante (muy *Apple Music*), y se lee perfecto incluso en barra de estado en monocromo.

### Logo 4 — *«Vinilo de Cristal»* (ideal para **Aurel** / **Koda**)
- **Geometría:** un **disco minimalista** compuesto por **dos arcos gruesos** con un punto central hueco (`negative space`) que sugiere tanto un **disco de vinilo** como un **botón de encendido/control táctil**.
- **Paleta:** degradado radial muy suave **azul noche `#1E1B4B` → negro `#090A10`** con arcos en **plata/ámbar suave `#FBBF24`**.
- **Por qué destaca:** vibra de *audiofilia y calidad Hi-Fi*, diferente al verde típico de Spotify.

### Logo 5 — *«Prisma Acústico»* (ideal para **Vekto**)
- **Geometría:** un **triángulo `Play` geométrico** dividido limpiamente en **2 planos** con un corte diagonal negativo (sugiriendo refracción del sonido en frecuencias).
- **Paleta:** fondo grafito `#0F1117` + plano frontal `#22D3EE` y plano trasero `#6366F1`.
- **Por qué destaca:** sensación de **app rápida, precisa y moderna**, inspirada en apps de productividad/ingeniería de gama alta.

### Reglas técnicas de entrega del icono en Android
- **Capa `foreground`:** vector XML puro (`108×108 dp`, logo centrado dentro de la zona segura de `66×66 dp`).
- **Capa `background`:** vector XML sólido o degradado sutil (adiós a los `.webp` pesados de 37 KB!).
- **Capa `monochrome`:** silueta de 1 color para **Themed Icons (Android 13+)**.
- **Resultado:** los recursos de icono bajan de **~200 KB en PNG/WebP** a **< 6 KB en XML vectoriales**.
