# Kosti-Dice · Retro Video Studio

A standalone Remotion workspace inside the Android repository. It does not change the Android app or its Gradle build.

## Preview

```bash
cd video-studio
npm install
npm run dev
```

## Render

```bash
npm run render
```

The first composition is a 15-second, 1080×1920 VHS / 1980s neon intro.

## Portrait source

The current composition uses `public/portrait-placeholder.svg`. Replace it with the approved portrait source as `public/portrait.jpg`, then update the image source in `src/Retro80s.tsx` to `staticFile("portrait.jpg")`.

The portrait source is intentionally not fabricated or substituted. The user's December 9 photo must be supplied in this conversation before it can be processed and added.
