# Dakwah Studio — Versi Web Statis

File `index.html` ini adalah versi web tunggal (*single-file static web app*) dari **Dakwah Studio** yang tidak memerlukan server backend atau proses build.

## Fitur Utama
- **Ide Generator**: 6 sudut pandang konten + pintasan momentum kalender Hijriyah + tombol **Jadikan Naskah →**.
- **Copywriter Narasi**: 15 framework copywriting carousel (PAS, AIDA, Open Loop, BAB, Storytelling, dll.), pilihan 5/7/10 slide, 5 gaya bahasa, watermark handle Brand Kit, caption & hashtag, plus tombol **Buat Visual →**.
- **Visual Studio Prompts**: Prompt bahasa Inggris *faceless* sesuai prinsip syariat, negative prompt otomatis, 6 gaya estetika, 4 rasio aspek, 5 suasana pencahayaan, dan preset adegan cepat.
- **Pustaka & Brand Kit White-Label**: Simpan draf otomatis di browser (`localStorage`), favorit, pencarian/filter, kustomisasi nama studio/handle/tagline/CTA, serta Ekspor & Impor JSON.
- **Tema Terang & Gelap** yang responsif di HP maupun desktop.

## Cara Membagikan ke Pembeli (Online Link)
Unggah file `web/index.html` ke salah satu layanan hosting statis gratis berikut untuk mendapatkan link publik yang bisa Anda bagikan ke pembeli:
1. **Netlify Drop**: buka `https://app.netlify.com/drop` lalu *drag & drop* folder `web/`.
2. **Vercel / Cloudflare Pages / GitHub Pages**: unggah folder `web/` sebagai situs statis.
3. **cPanel / Hosting sendiri**: unggah `index.html` ke folder `public_html/dakwah-studio/`.

## Cara Pemakaian oleh Pembeli
1. Pembeli membuka alamat website yang Anda bagikan.
2. Klik tombol **Atur Key** di pojok kanan atas dan masukkan **Gemini API Key** milik sendiri (bisa didapat gratis di [Google AI Studio](https://aistudio.google.com/apikey)).
3. API Key disimpan secara lokal hanya di browser pengguna (`localStorage`) tanpa ditanam di dalam kode file.
