import React, { useState } from 'react';
import { View, Text, TextInput, ScrollView, StyleSheet } from 'react-native';
import { colors, spacing, borderRadius, typography } from '../../theme';
import { Button } from '../common/Button';
import { assistantApi } from '../../services/api';
import type { AssistantMessage } from '../../types';

interface ChatItem extends AssistantMessage {
  sources?: string[];
}

interface AssistantChatBoxProps {
  medicalExaminationId?: string;
}

const HISTORY_SIZE = 6;
const MAX_LENGTH = 1000;
const NOTE =
  'Trợ lý chỉ cung cấp thông tin tham khảo, không thay thế chẩn đoán của bác sĩ. Trường hợp khẩn cấp, gọi 115.';

export const AssistantChatBox: React.FC<AssistantChatBoxProps> = ({ medicalExaminationId }) => {
  const [messages, setMessages] = useState<ChatItem[]>([]);
  const [input, setInput] = useState('');
  const [sending, setSending] = useState(false);
  const [error, setError] = useState('');

  const send = async () => {
    const question = input.trim();
    if (!question || sending) return;
    const history = messages
      .slice(-HISTORY_SIZE)
      .map(({ role, content }) => ({ role, content }));
    setMessages((prev) => [...prev, { role: 'user', content: question }]);
    setInput('');
    setError('');
    setSending(true);
    try {
      const response = await assistantApi.ask(question, history, medicalExaminationId);
      if (response.success && response.data) {
        const { answer, sources } = response.data;
        setMessages((prev) => [...prev, { role: 'assistant', content: answer, sources }]);
      } else {
        setError('Không thể nhận câu trả lời. Vui lòng thử lại.');
      }
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Không thể nhận câu trả lời. Vui lòng thử lại.');
    } finally {
      setSending(false);
    }
  };

  return (
    <View style={styles.container}>
      <Text style={styles.note}>{NOTE}</Text>
      <ScrollView style={styles.list} contentContainerStyle={styles.listContent}>
        {messages.map((m, i) => {
          const isUser = m.role === 'user';
          return (
            <View key={i} style={[styles.row, isUser ? styles.rowUser : styles.rowAssistant]}>
              <View
                testID={isUser ? 'assistant-message-user' : 'assistant-message-assistant'}
                style={[styles.bubble, isUser ? styles.bubbleUser : styles.bubbleAssistant]}
              >
                <Text style={styles.text}>{m.content}</Text>
                {m.sources && m.sources.length > 0 ? (
                  <Text style={styles.sources}>Nguồn: {m.sources.join(', ')}</Text>
                ) : null}
              </View>
            </View>
          );
        })}
        {sending ? <Text style={styles.status}>Đang trả lời...</Text> : null}
        {error ? (
          <Text testID="assistant-error" style={styles.error}>
            {error} Bạn có thể gửi lại câu hỏi.
          </Text>
        ) : null}
      </ScrollView>
      <View style={styles.inputRow}>
        <TextInput
          testID="assistant-input"
          style={styles.input}
          value={input}
          onChangeText={setInput}
          placeholder="Nhập câu hỏi"
          placeholderTextColor={colors.textLight}
          multiline
          maxLength={MAX_LENGTH}
        />
        <View testID="assistant-send">
          <Button title="Gửi" onPress={send} disabled={sending || !input.trim()} />
        </View>
      </View>
    </View>
  );
};

const styles = StyleSheet.create({
  container: { flex: 1 },
  note: {
    ...typography.bodySmall,
    color: colors.textSecondary,
    backgroundColor: colors.surfaceAlt,
    borderRadius: borderRadius.sm,
    padding: spacing.sm,
    marginBottom: spacing.sm,
  },
  list: { flex: 1 },
  listContent: { paddingVertical: spacing.sm, gap: spacing.sm },
  row: { flexDirection: 'row' },
  rowUser: { justifyContent: 'flex-end' },
  rowAssistant: { justifyContent: 'flex-start' },
  bubble: {
    maxWidth: '85%',
    borderRadius: borderRadius.md,
    padding: spacing.sm + 2,
    borderWidth: 1,
  },
  bubbleUser: { backgroundColor: colors.borderLight, borderColor: colors.border },
  bubbleAssistant: { backgroundColor: colors.surface, borderColor: colors.border },
  text: { ...typography.body, color: colors.text },
  sources: { ...typography.caption, color: colors.textLight, marginTop: spacing.xs },
  status: { ...typography.bodySmall, color: colors.textSecondary },
  error: { ...typography.bodySmall, color: colors.error },
  inputRow: { flexDirection: 'row', alignItems: 'flex-end', gap: spacing.sm, paddingTop: spacing.sm },
  input: {
    flex: 1,
    ...typography.body,
    color: colors.text,
    backgroundColor: colors.surface,
    borderWidth: 1,
    borderColor: colors.border,
    borderRadius: borderRadius.md,
    paddingHorizontal: spacing.md,
    paddingVertical: spacing.sm,
    maxHeight: 120,
  },
});
