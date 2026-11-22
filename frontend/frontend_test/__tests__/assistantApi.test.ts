import { assistantApi, setApiToken, splitDataUrl } from '../../src/services/api';

global.fetch = jest.fn();

const ok = (data: unknown) => ({
  json: () => Promise.resolve({ success: true, message: 'ok', data, statusCode: 200 }),
});

function call(i = 0) {
  const [url, init] = (fetch as jest.Mock).mock.calls[i];
  return { url, init, body: JSON.parse(init.body) };
}

describe('assistantApi.ask', () => {
  const history = [{ role: 'user' as const, content: 'xin chao' }];

  beforeEach(() => {
    (fetch as jest.Mock).mockReset();
    (fetch as jest.Mock).mockResolvedValue(ok({ answer: 'a', sources: [] }));
    setApiToken('tok');
  });

  it('omits image when absent', async () => {
    await assistantApi.ask('Sot cao?', history, 'exam-1');
    const { url, init, body } = call();
    expect(url).toBe('http://localhost:8080/api/assistant/ask');
    expect(init.method).toBe('POST');
    expect(body).toEqual({ question: 'Sot cao?', history, medicalExaminationId: 'exam-1' });
    expect('image' in body).toBe(false);
  });

  it('sends image mimeType and base64 data without the data URL prefix', async () => {
    const image = splitDataUrl('data:image/png;base64,iVBORw0KGgo=')!;
    await assistantApi.ask('Anh nay la gi?', [], undefined, image);
    expect(call().body).toEqual({
      question: 'Anh nay la gi?',
      history: [],
      image: { mimeType: 'image/png', data: 'iVBORw0KGgo=' },
    });
  });
});

describe('splitDataUrl', () => {
  it('splits a base64 data URL', () => {
    expect(splitDataUrl('data:image/jpeg;base64,/9j/4AAQ')).toEqual({
      mimeType: 'image/jpeg',
      data: '/9j/4AAQ',
    });
  });

  it('returns null for non-base64 or malformed input', () => {
    expect(splitDataUrl('data:image/png,abc')).toBeNull();
    expect(splitDataUrl('https://example.com/a.png')).toBeNull();
    expect(splitDataUrl('data:image/png;base64,')).toBeNull();
  });
});
