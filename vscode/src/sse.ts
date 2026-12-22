import { t } from './i18n';

export async function readSse(
  response: Response,
  onMessage: (chunk: string) => void
): Promise<void> {
  if (!response.body) {
    throw new Error(t('error.emptyResponse'));
  }

  const reader = response.body.getReader();
  const decoder = new TextDecoder();
  let buffer = '';
  let eventDataLines: string[] = [];

  const flushEvent = (): boolean => {
    if (eventDataLines.length === 0) {
      return false;
    }
    const payload = eventDataLines.join('\n');
    eventDataLines = [];
    if (payload.trim() === '[DONE]') {
      return true;
    }
    onMessage(cleanPayload(payload));
    return false;
  };

  const processLine = (rawLine: string): boolean => {
    const line = rawLine.replace(/\r$/, '');
    if (line === '') {
      return flushEvent();
    }
    const payload = sseDataPayload(line);
    if (payload !== null) {
      eventDataLines.push(payload);
      return false;
    }
    if (!line.startsWith(':') && !line.startsWith('event:') && !line.startsWith('id:') && !line.startsWith('retry:')) {
      eventDataLines.push(cleanPayload(line));
    }
    return false;
  };

  while (true) {
    const { done, value } = await reader.read();
    if (done) {
      if (buffer.length > 0) {
        for (const line of buffer.split('\n')) {
          if (processLine(line)) {
            return;
          }
        }
      }
      flushEvent();
      return;
    }
    buffer += decoder.decode(value, { stream: true });
    const lines = buffer.split('\n');
    buffer = lines.pop() || '';
    for (const line of lines) {
      if (processLine(line)) {
        return;
      }
    }
  }
}

function sseDataPayload(line: string): string | null {
  const match = line.replace(/\r$/, '').match(/^\s*data:(.*)$/);
  return match ? match[1] : null;
}

function cleanPayload(payload: string): string {
  return payload.replace(/^\s*data:/, '');
}
