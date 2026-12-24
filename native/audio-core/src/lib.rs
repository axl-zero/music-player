//! Núcleo nativo opcional de Koda (`koda-audio-core`).
//!
//! Diseñado para compilarse con `cargo-ndk` únicamente cuando el usuario active
//! el módulo pesado opcional (Chromaprint/AcoustID y waveform FFT rápido), sin
//! inflar el APK base de Koda (~2.53 MB).

/// Calcula picos de envolvente (0..=100) divididos en `bars` segmentos para waveform UI.
pub fn compute_waveform_peaks(pcm16: &[i16], bars: usize) -> Vec<u8> {
    if pcm16.is_empty() || bars == 0 {
        return vec![0; bars];
    }
    let chunk_size = (pcm16.len() / bars).max(1);
    (0..bars)
        .map(|i| {
            let start = i * chunk_size;
            let end = (start + chunk_size).min(pcm16.len());
            if start >= pcm16.len() {
                return 0u8;
            }
            let max_abs = pcm16[start..end]
                .iter()
                .map(|s| s.saturating_abs() as u32)
                .max()
                .unwrap_or(0);
            ((max_abs * 100) / 32767).min(100) as u8
        })
        .collect()
}

/// Calcula energía RMS normalizada (0.0..=1.0).
pub fn compute_rms(pcm16: &[i16]) -> f32 {
    if pcm16.is_empty() {
        return 0.0;
    }
    let sum_sq: f64 = pcm16
        .iter()
        .map(|&s| {
            let v = s as f64 / 32768.0;
            v * v
        })
        .sum();
    ((sum_sq / pcm16.len() as f64).sqrt() * 3.5).clamp(0.0, 1.0) as f32
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn waveform_and_rms_work_on_silence_and_peaks() {
        let silent = vec![0i16; 1600];
        assert_eq!(compute_rms(&silent), 0.0);
        assert_eq!(compute_waveform_peaks(&silent, 4), vec![0, 0, 0, 0]);

        let mut signal = vec![0i16; 400];
        signal[100] = 16384;
        let peaks = compute_waveform_peaks(&signal, 4);
        assert_eq!(peaks.len(), 4);
        assert!(peaks[1] >= 49);
        assert!(compute_rms(&signal) > 0.0);
    }
}
