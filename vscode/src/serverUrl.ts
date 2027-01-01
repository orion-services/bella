export interface InspectedUrl {
  globalValue?: string;
  workspaceValue?: string;
  workspaceFolderValue?: string;
}

export interface ResolvedUrl {
  value: string;
  allowed: boolean;
  ignoredWorkspaceUrl?: string;
}

/**
 * Application-scoped URLs come from user settings only.
 * A workspace or folder value is reported and never used.
 */
export function resolveServerUrl(inspected: InspectedUrl | undefined, fallback: string): ResolvedUrl {
  const configured = trimSlash(inspected?.globalValue || fallback);
  const allowed = isAllowedUrl(configured);
  const workspace = inspected?.workspaceValue || inspected?.workspaceFolderValue;
  return {
    value: allowed ? configured : trimSlash(fallback),
    allowed,
    ignoredWorkspaceUrl: workspace ? trimSlash(workspace) : undefined
  };
}

export function isAllowedUrl(value: string): boolean {
  try {
    const url = new URL(value);
    if (url.protocol === 'https:') {
      return true;
    }
    return url.protocol === 'http:' && (url.hostname === 'localhost' || url.hostname === '127.0.0.1');
  } catch {
    return false;
  }
}

function trimSlash(value: string): string {
  return value.replace(/\/+$/, '');
}
