import React, { useCallback, useState } from 'react';
import { ActivityIndicator, ScrollView, Text, View } from 'react-native';
import { RouteProp, useFocusEffect, useNavigation, useRoute } from '@react-navigation/native';
import { borderRadius, colors, spacing } from '../../../theme';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import { supportApi } from '../../../services/staffApi';
import { errorText, isAgentMessage, unwrap } from '../../../utils/staff';
import type { RootNavigation, RootStackParamList } from '../../../types';
import type { ChatMessage } from '../../../types/staff';
import { staffStyles as s } from '../styles';

// There is no websocket client yet, so new messages appear on "Tải lại" or after sending.
export const SupportChatScreen: React.FC = () => {
  const navigation = useNavigation<RootNavigation>();
  const { conversationId, userName } = useRoute<RouteProp<RootStackParamList, 'SupportChat'>>().params;
  const [messages, setMessages] = useState<ChatMessage[]>([]);
  const [text, setText] = useState('');
  const [loading, setLoading] = useState(true);
  const [sending, setSending] = useState(false);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    try {
      setMessages((await unwrap(supportApi.messages(conversationId))).messages ?? []);
      setError('');
    } catch (e) {
      setError(errorText(e));
    } finally {
      setLoading(false);
    }
  }, [conversationId]);

  useFocusEffect(
    useCallback(() => {
      load();
    }, [load]),
  );

  const send = async () => {
    const message = text.trim();
    if (!message) return;
    setSending(true);
    try {
      await unwrap(supportApi.send(conversationId, message));
      setText('');
      await load();
    } catch (e) {
      setError(errorText(e));
    } finally {
      setSending(false);
    }
  };

  const close = async () => {
    try {
      await unwrap(supportApi.close(conversationId));
      navigation.goBack();
    } catch (e) {
      setError(errorText(e));
    }
  };

  return (
    <View style={s.container}>
      <ScrollView contentContainerStyle={s.scroll} keyboardShouldPersistTaps="handled">
        <View style={s.content}>
          <View style={s.spread}>
            <Text style={s.heading}>{userName || 'Khách hàng'}</Text>
            <View style={s.row}>
              <Button title="Tải lại" size="sm" variant="ghost" onPress={load} />
              <Button title="Kết thúc" size="sm" variant="outline" onPress={close} />
            </View>
          </View>
          {loading ? <ActivityIndicator color={colors.primary} /> : null}
          {error ? <Text style={s.error}>{error}</Text> : null}
          {messages.map((m) => {
            const mine = isAgentMessage(m);
            return (
              <View
                key={m.messageId}
                style={{
                  alignSelf: mine ? 'flex-end' : 'flex-start',
                  maxWidth: '80%',
                  backgroundColor: mine ? colors.primary : colors.surface,
                  borderRadius: borderRadius.md,
                  padding: spacing.sm,
                  marginBottom: spacing.sm,
                }}
              >
                <Text style={[s.text, mine && { color: colors.white }]}>{m.message}</Text>
              </View>
            );
          })}
          <Input placeholder="Nhập tin nhắn" value={text} onChangeText={setText} maxLength={2000} multiline />
          <Button title="Gửi" onPress={send} loading={sending} disabled={!text.trim()} />
        </View>
      </ScrollView>
    </View>
  );
};
