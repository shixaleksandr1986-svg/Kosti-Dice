import React from "react";
import {
  AbsoluteFill,
  Img,
  interpolate,
  staticFile,
  useCurrentFrame,
  useVideoConfig,
} from "remotion";
import { getRetroTitle } from "./retro";

export const Retro80s: React.FC = () => {
  const frame = useCurrentFrame();
  const { fps, durationInFrames } = useVideoConfig();
  const progress = frame / durationInFrames;
  const zoom = interpolate(frame, [0, durationInFrames], [1.04, 1.16]);
  const titleOpacity = interpolate(frame, [fps * 1.2, fps * 2.2, fps * 5.2, fps * 6.2], [0, 1, 1, 0], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
  });
  const titleY = interpolate(frame, [fps * 1.2, fps * 2.2], [45, 0], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
  });
  const flicker = frame % 17 === 0 ? 0.88 : 1;
  const title = getRetroTitle("ГЕРОЙ 80-Х");

  return (
    <AbsoluteFill style={{ backgroundColor: "#080817", overflow: "hidden", color: "white" }}>
      <AbsoluteFill style={{ transform: `scale(${zoom})` }}>
        <Img
          src={staticFile("portrait-placeholder.svg")}
          style={{ width: "100%", height: "100%", objectFit: "cover", filter: "saturate(0.82) contrast(1.12)" }}
        />
      </AbsoluteFill>

      <AbsoluteFill style={{ background: "linear-gradient(180deg, rgba(5,5,20,.12), rgba(5,5,20,.76))" }} />
      <AbsoluteFill style={{
        opacity: 0.5,
        backgroundImage: "linear-gradient(rgba(0,245,255,.18) 1px, transparent 1px), linear-gradient(90deg, rgba(0,245,255,.18) 1px, transparent 1px)",
        backgroundSize: "72px 72px",
        transform: `perspective(500px) rotateX(58deg) translateY(${progress * 90}px) scale(1.7)`,
        transformOrigin: "bottom",
      }} />

      <AbsoluteFill style={{
        opacity: flicker,
        background: "repeating-linear-gradient(0deg, rgba(0,0,0,.22) 0px, rgba(0,0,0,.22) 1px, transparent 2px, transparent 5px)",
        mixBlendMode: "multiply",
      }} />

      <AbsoluteFill style={{ justifyContent: "center", alignItems: "center", padding: 80 }}>
        <div style={{
          opacity: titleOpacity,
          transform: `translateY(${titleY}px)`,
          textAlign: "center",
          fontFamily: "Arial Black, Impact, sans-serif",
          fontSize: 112,
          fontWeight: 900,
          letterSpacing: 5,
          lineHeight: 0.98,
          color: "#fff",
          textShadow: "0 0 12px #00eaff, 0 0 35px #ff2bd6, 8px 8px 0 #6517a5",
        }}>{title}</div>
        <div style={{
          opacity: titleOpacity,
          marginTop: 32,
          fontFamily: "Arial, sans-serif",
          fontSize: 28,
          letterSpacing: 14,
          color: "#70f7ff",
          textShadow: "0 0 18px #00eaff",
        }}>1986 • VHS • NEON NIGHTS</div>
      </AbsoluteFill>

      <AbsoluteFill style={{ justifyContent: "flex-end", padding: 54 }}>
        <div style={{ display: "flex", justifyContent: "space-between", fontFamily: "monospace", fontSize: 22, color: "rgba(255,255,255,.8)" }}>
          <span>PLAY ▶</span>
          <span>SP • 00:00:{String(Math.floor(frame / fps)).padStart(2, "0")}</span>
        </div>
      </AbsoluteFill>
      <AbsoluteFill style={{ border: "22px solid rgba(255,255,255,.035)", pointerEvents: "none" }} />
    </AbsoluteFill>
  );
};
