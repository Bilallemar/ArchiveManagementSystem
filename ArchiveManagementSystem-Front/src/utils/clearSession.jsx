// Logs the user out of this browser but keeps the display settings
const KEEP = ["theme", "app-language"];

export const clearSession = () => {
  const kept = KEEP.map((key) => [key, localStorage.getItem(key)]);
  localStorage.clear();
  kept.forEach(([key, value]) => {
    if (value !== null) localStorage.setItem(key, value);
  });
};
