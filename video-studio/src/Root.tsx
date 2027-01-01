import React from "react";
import { Composition } from "remotion";
import { Retro80s } from "./Retro80s";

export const RemotionRoot: React.FC = () => (
  <>
    <Composition
      id="Retro80s"
      component={Retro80s}
      durationInFrames={450}
      fps={30}
      width={1080}
      height={1920}
    />
  </>
);
