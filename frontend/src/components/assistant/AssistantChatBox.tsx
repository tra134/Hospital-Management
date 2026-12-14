import React, { useCallback, useEffect, useRef, useState } from 'react';
import {
  View,
  Text,
  TextInput,
  ScrollView,
  StyleSheet,
  Image,
  Pressable,
  Platform,
  type NativeSyntheticEvent,
  type TextInputKeyPressEventData,
} from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { colors, spacing, borderRadius, typography } from '../../theme';
import { Button } from '../common/Button';
import { ApiError, assistantApi, splitDataUrl } from '../../services/api';
import type { AssistantMessage } from '../../types';

interface ChatItem extends AssistantMessage {
  sources?: string[];
  /** Data URL, display only; never sent back in history. */
  imageUri?: string;
}

interface AssistantChatBoxProps {
  medicalExaminationId?: string;
}

const HISTORY_SIZE = 6;
const MAX_LENGTH = 1000;
const NOTE =
  'Trợ lý chỉ cung cấp thông tin tham khảo, không thay thế chẩn đoán của bác sĩ. Trường hợp khẩn cấp, gọi 115.';
const GENERIC_ERROR = 'Không thể nhận câu trả lời. Vui lòng thử lại.';
const RETRY_HINT = ' Bạn có thể gửi lại câu hỏi.';
const IMAGE_PROMPT = 'Hãy mô tả và giải thích ảnh này.';
const IMAGE_TYPES = ['image/png', 'image/jpeg', 'image/webp', 'image/gif'];
const MAX_IMAGE_BYTES = 4 * 1024 * 1024;
const isWeb = Platform.OS === 'web';

export const AssistantChatBox: React.FC<AssistantChatBoxProps> = ({ medicalExaminationId }) => {
  const [messages, setMessages] = useState<ChatItem[]>([]);
  const [input, setInput] = useState('');
  const [sending, setSending] = useState(false);
  const [error, setError] = useState('');
  const [image, setImage] = useState<string | null>(null);
  const inputRef = useRef<TextInput>(null);

  const attachFile = useCallback((file: File) => {
    if (!IMAGE_TYPES.includes(file.type)) {
      setError('Chỉ hỗ trợ ảnh PNG, JPEG, WEBP hoặc GIF.');
      return;
    }
    if (file.size > MAX_IMAGE_BYTES) {
      setError('Ảnh vượt quá dung lượng tối đa 4 MB.');
      return;
    }
    const reader = new FileReader();
    reader.onload = () => {
      if (typeof reader.result === 'string') {
        setImage(reader.result);
        setError('');
      }
    };
    reader.onerror = () => setError('Không đọc được ảnh.');
    reader.readAsDataURL(file);
  }, []);

  // react-native-web's TextInput does not forward onPaste, so listen on the DOM node.
  useEffect(() => {
    if (!isWeb) return;
    const node = inputRef.current as unknown as HTMLElement | null;
    if (!node?.addEventListener) return;
    const onPaste = (e: ClipboardEvent) => {
      const item = Array.from(e.clipboardData?.items ?? []).find(
        (i) => i.kind === 'file' && i.type.startsWith('image/')
      );
      const file = item?.getAsFile();
      if (!file) return;
      e.preventDefault();
      attachFile(file);
    };
    node.addEventListener('paste', onPaste);
    return () => node.removeEventListener('paste', onPaste);
  }, [attachFile]);

  const pickImage = () => {
    const picker = document.createElement('input');
    picker.type = 'file';
    picker.accept = 'image/*';
    picker.onchange = () => {
      const file = picker.files?.[0];
      if (file) attachFile(file);
    };
    picker.click();
  };

  const send = async () => {
    const text = input.trim();
    if (sending || (!text && !image)) return;
    const question = text || IMAGE_PROMPT;
    const attached = image ? splitDataUrl(image) : null;
    const history = messages
      .slice(-HISTORY_SIZE)
      .map(({ role, content }) => ({ role, content }));
    setMessages((prev) => [...prev, { role: 'user', content: question, imageUri: image ?? undefined }]);
    setInput('');
    setImage(null);
    setError('');
    setSending(true);
    try {
      const response = attached
        ? await assistantApi.ask(question, history, medicalExaminationId, attached)
        : await assistantApi.ask(question, history, medicalExaminationId);
      if (response.success && response.data) {
        const { answer, sources } = response.data;
        setMessages((prev) => [...prev, { role: 'assistant', content: answer, sources }]);
      } else {
        setError((response.message || GENERIC_ERROR) + RETRY_HINT);
      }
    } catch (e) {
      setError((e instanceof ApiError ? e.message : GENERIC_ERROR) + RETRY_HINT);
    } finally {
      setSending(false);
    }
  };

  // Web: Enter sends, Shift+Enter keeps the default newline.
  const onKeyPress = (e: NativeSyntheticEvent<TextInputKeyPressEventData>) => {
    if (!isWeb) return;
    const key = e.nativeEvent as unknown as KeyboardEvent;
    if (key.key === 'Enter' && !key.shiftKey && !key.isComposing) {
      e.preventDefault();
      send();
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
                {isUser ? null : <Ionicons name="sparkles-outline" size={14} color={colors.primary} style={styles.sparkle} />}
                {m.imageUri ? <Image source={{ uri: m.imageUri }} style={styles.messageImage} /> : null}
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
            {error}
          </Text>
        ) : null}
      </ScrollView>
      {image ? (
        <View style={styles.preview}>
          <Image testID="assistant-image-preview" source={{ uri: image }} style={styles.previewImage} />
          <Pressable
            testID="assistant-image-remove"
            accessibilityLabel="Xóa ảnh"
            onPress={() => setImage(null)}
            style={styles.previewRemove}
          >
            <Ionicons name="close-circle-outline" size={22} color={colors.textSecondary} />
          </Pressable>
        </View>
      ) : null}
      <View style={styles.inputRow}>
        {isWeb ? (
          <Pressable
            testID="assistant-attach"
            accessibilityLabel="Đính kèm ảnh"
            onPress={pickImage}
            disabled={sending}
            style={styles.iconButton}
          >
            <Ionicons name="image-outline" size={24} color={colors.primary} />
          </Pressable>
        ) : null}
        <TextInput
          ref={inputRef}
          testID="assistant-input"
          style={styles.input}
          value={input}
          onChangeText={setInput}
          placeholder="Nhập câu hỏi"
          placeholderTextColor={colors.textLight}
          multiline
          maxLength={MAX_LENGTH}
          onKeyPress={onKeyPress}
          returnKeyType="send"
          blurOnSubmit={false}
          submitBehavior={isWeb ? undefined : 'submit'}
          onSubmitEditing={isWeb ? undefined : send}
        />
        <View testID="assistant-send">
          <Button title="Gửi" onPress={send} disabled={sending || (!input.trim() && !image)} />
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
    paddingHorizontal: spacing.md,
  },
  bubbleUser: { backgroundColor: colors.primaryLight, borderBottomRightRadius: borderRadius.sm },
  bubbleAssistant: { backgroundColor: colors.surfaceAlt, borderBottomLeftRadius: borderRadius.sm },
  sparkle: { marginBottom: spacing.xs },
  text: { ...typography.body, color: colors.text },
  messageImage: { width: 160, height: 160, borderRadius: borderRadius.sm, marginBottom: spacing.xs },
  preview: { alignSelf: 'flex-start', marginTop: spacing.sm },
  previewImage: { width: 64, height: 64, borderRadius: borderRadius.sm },
  previewRemove: { position: 'absolute', top: -10, right: -10 },
  iconButton: { padding: spacing.xs, paddingBottom: spacing.sm },
  sources: { ...typography.caption, color: colors.textLight, marginTop: spacing.xs },
  status: { ...typography.bodySmall, color: colors.textSecondary },
  error: { ...typography.bodySmall, color: colors.error },
  inputRow: { flexDirection: 'row', alignItems: 'flex-end', gap: spacing.sm, paddingTop: spacing.sm },
  input: {
    flex: 1,
    ...typography.body,
    color: colors.text,
    backgroundColor: colors.surfaceAlt,
    borderRadius: borderRadius.xl,
    paddingHorizontal: spacing.md,
    paddingVertical: spacing.sm,
    maxHeight: 120,
  },
});
