export const APP_MODE: "DEMO" | "API" =
  import.meta.env.VITE_APP_MODE === "API" ? "API" : "DEMO";
