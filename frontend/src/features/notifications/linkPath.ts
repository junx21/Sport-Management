/** The link of a notification is a full URL; inside the app only the path is used. */
export function linkPath(link: string | undefined): string | null {
  if (!link) return null;
  try {
    const url = new URL(link, window.location.origin);
    return url.pathname + url.search;
  } catch {
    return null;
  }
}
