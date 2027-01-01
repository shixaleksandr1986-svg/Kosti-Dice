export function getRetroTitle(name: string): string {
  const cleanName = name.trim();
  return cleanName ? cleanName.toLocaleUpperCase("ru-RU") : "ГЕРОЙ 80-Х";
}
