import React, { useCallback, useState } from 'react';
import { ActivityIndicator, ScrollView, Text, TouchableOpacity, View } from 'react-native';
import { useFocusEffect, useNavigation } from '@react-navigation/native';
import { colors } from '../../../theme';
import { Card } from '../../../components/common/Card';
import { Button } from '../../../components/common/Button';
import { supportApi } from '../../../services/staffApi';
import { errorText, unwrap } from '../../../utils/staff';
import type { RootNavigation } from '../../../types';
import type { Conversation } from '../../../types/staff';
import { staffStyles as s } from '../styles';

export const SupportConversationsScreen: React.FC = () => {
  const navigation = useNavigation<RootNavigation>();
  const [waiting, setWaiting] = useState<Conversation[]>([]);
  const [mine, setMine] = useState<Conversation[]>([]);
  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState<string | null>(null);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const [waitingList, mineList] = await Promise.all([unwrap(supportApi.waiting()), unwrap(supportApi.mine())]);
      setWaiting(waitingList ?? []);
      setMine(mineList ?? []);
      setError('');
    } catch (e) {
      setError(errorText(e));
    } finally {
      setLoading(false);
    }
  }, []);

  useFocusEffect(
    useCallback(() => {
      load();
    }, [load]),
  );

  const open = (c: Conversation) =>
    navigation.navigate('SupportChat', { conversationId: c.conversationId, userName: c.userName ?? '' });

  const accept = async (c: Conversation) => {
    setBusyId(c.conversationId);
    try {
      await unwrap(supportApi.accept(c.conversationId));
      open(c);
    } catch (e) {
      setError(errorText(e));
    } finally {
      setBusyId(null);
    }
  };

  const renderItem = (c: Conversation, action: React.ReactNode) => (
    <View key={c.conversationId} style={[s.listRow, s.spread]}>
      <View style={s.flex}>
        <Text style={s.text}>{c.userName ?? '-'}</Text>
        {c.lastMessage ? (
          <Text style={s.secondary} numberOfLines={1}>
            {c.lastMessage}
          </Text>
        ) : null}
      </View>
      {action}
    </View>
  );

  return (
    <View style={s.container}>
      <ScrollView contentContainerStyle={s.scroll}>
        <View style={s.content}>
          <View style={s.spread}>
            <Text style={s.heading}>Hỗ trợ khách hàng</Text>
            <Button title="Tải lại" size="sm" variant="ghost" onPress={load} />
          </View>
          {loading ? <ActivityIndicator color={colors.primary} /> : null}
          {error ? <Text style={s.error}>{error}</Text> : null}
          <Card style={s.card}>
            <Text style={s.title}>Đang chờ ({waiting.length})</Text>
            {waiting.length === 0 ? <Text style={s.secondary}>Không có cuộc trò chuyện chờ</Text> : null}
            {waiting.map((c) =>
              renderItem(
                c,
                <Button title="Nhận" size="sm" loading={busyId === c.conversationId} onPress={() => accept(c)} />,
              ),
            )}
          </Card>
          <Card style={s.card}>
            <Text style={s.title}>Của tôi ({mine.length})</Text>
            {mine.length === 0 ? <Text style={s.secondary}>Chưa nhận cuộc trò chuyện nào</Text> : null}
            {mine.map((c) =>
              renderItem(
                c,
                <TouchableOpacity onPress={() => open(c)}>
                  <Text style={s.strong}>Mở</Text>
                </TouchableOpacity>,
              ),
            )}
          </Card>
        </View>
      </ScrollView>
    </View>
  );
};
