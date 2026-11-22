// @ts-nocheck
import '@testing-library/react-native/matchers';
import React from 'react';
import { render, fireEvent, screen, waitFor } from '@testing-library/react-native';
import { AssistantChatBox } from '../src/components/assistant/AssistantChatBox';
import { assistantApi } from '../src/services/api';

jest.mock('@expo/vector-icons', () => ({ Ionicons: () => null }));

jest.mock('../src/services/api', () => ({
  ...jest.requireActual('../src/services/api'),
  assistantApi: { ask: jest.fn() },
}));

const ask = assistantApi.ask as jest.Mock;
const { ApiError } = jest.requireActual('../src/services/api');

const ok = (data) => ({ success: true, message: '', data, statusCode: 200 });

async function send(text: string) {
  await fireEvent.changeText(screen.getByTestId('assistant-input'), text);
  await fireEvent.press(screen.getByText('Gửi'));
}

describe('AssistantChatBox', () => {
  beforeEach(() => {
    ask.mockReset();
  });

  it('shows the user message, then the answer and sources', async () => {
    ask.mockResolvedValue(ok({ answer: 'Uong nhieu nuoc', sources: ['Huong dan A'] }));
    await render(<AssistantChatBox />);

    await send('Toi bi sot');

    expect(screen.getByTestId('assistant-message-user')).toHaveTextContent('Toi bi sot');
    await waitFor(() =>
      expect(screen.getByTestId('assistant-message-assistant')).toHaveTextContent(/Uong nhieu nuoc/)
    );
    expect(screen.getByText(/^Nguồn:/)).toHaveTextContent(/Huong dan A/);
    expect(ask).toHaveBeenCalledWith('Toi bi sot', [], undefined);
  });

  it('ignores send for empty input', async () => {
    await render(<AssistantChatBox />);

    expect(screen.getByText('Gửi').parent.props.accessibilityState.disabled).toBe(true);
    await fireEvent.press(screen.getByText('Gửi'));
    await send('   ');

    expect(ask).not.toHaveBeenCalled();
    expect(screen.queryByTestId('assistant-message-user')).toBeNull();
  });

  it('shows the ApiError message on failure', async () => {
    ask.mockRejectedValue(new ApiError('Het luot hoi', 429));
    await render(<AssistantChatBox />);

    await send('Xin chao');

    await waitFor(() => expect(screen.getByTestId('assistant-error')).toHaveTextContent(/Het luot hoi/));
  });

  it('passes at most the last 6 messages as history', async () => {
    ask.mockResolvedValue(ok({ answer: 'tra loi', sources: [] }));
    await render(<AssistantChatBox />);

    for (let i = 1; i <= 5; i++) {
      await send(`cau ${i}`);
      await waitFor(() => expect(ask).toHaveBeenCalledTimes(i));
      await waitFor(() => expect(screen.getAllByTestId('assistant-message-assistant')).toHaveLength(i));
    }

    const history = ask.mock.calls[4][1];
    expect(history.length).toBeLessThanOrEqual(6);
    expect(history.length).toBe(6);
    expect(history[history.length - 1]).toEqual({ role: 'assistant', content: 'tra loi' });
  });

  it('forwards medicalExaminationId', async () => {
    ask.mockResolvedValue(ok({ answer: 'ok', sources: [] }));
    await render(<AssistantChatBox medicalExaminationId="exam-1" />);

    await send('Ket qua kham?');

    await waitFor(() => expect(ask).toHaveBeenCalledWith('Ket qua kham?', [], 'exam-1'));
  });
});
