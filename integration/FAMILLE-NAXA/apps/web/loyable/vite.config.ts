import {defineConfig} from "vite";
import react from "@vitejs/plugin-react";
import {marketPhotoPlugin} from "./market-build-photos.mjs";

export default defineConfig({plugins:[react(),marketPhotoPlugin()]});
