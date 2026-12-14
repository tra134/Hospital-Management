import React, { useCallback, useState } from 'react';
import { ActivityIndicator, ScrollView, Text, TouchableOpacity, View } from 'react-native';
import { useFocusEffect, useNavigation } from '@react-navigation/native';
import { colors } from '../../../theme';
import { Button } from '../../../components/common/Button';
import { useAuth } from '../../../context/AuthContext';
import { notificationApi } from '../../../services/staffApi';
import { errorText, formatDay, notificationTarget, notificationTitle, unwrap } from '../../../utils/staff';
import type { RootNavigation } from '../../../types';
import type { StaffNotification } from '../../../types/staff';
import { Chip } from '../Chip';
import { staffStyles as s } from '../styles';

const LIMIT = 10;

export const StaffNotificationsScreen: React.FC = () => {
  const navigation = useNavigation<RootNavigation>();
  const { user } = useAuth();
  const [unreadOnly, setUnreadOnly] = useState(false);
  const [page, setPage] = useState(1);
  const [totalPages, setTotalPages] = useState(1);
  const [items, setItems] = useState<StaffNotification[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = useCallback(
    async (nextPage: number, onlyUnread: boolean) => {
      setLoading(true);
      try {
        const data = await unwrap(notificationApi.list(onlyUnread, nextPage, LIMIT));
        setItems(data.items);
        setTotalPages(Math.max(data.totalPages, 1));
        setError('');
      } catch (e) {
        setError(errorText(e));
      } finally {
        setLoading(false);
      }
    },
    [],
  );

  useFocusEffect(
    useCallback(() => {
      load(page, unreadOnly);
    }, [load, page, unreadOnly]),
  );

  const open = async (n: StaffNotification) => {
    try {
      if (!n.read) {
        await unwrap(notificationApi.markRead(n.staffNotificationId));
        setItems((list) => list.map((x) => (x.staffNotificationId === n.staffNotificationId ? { ...x, read: true } : x)));
      }
    } catch (e) {
      setError(errorText(e));
      return;
    }
    const target = notificationTarget(n, user?.role);
    // navigate's overloads cannot take a computed screen name.
    if (target) (navigation.navigate as (name: string, params?: object) => void)(target.name, target.params);
  };

  const readAll = async () => {
    try {
      await unwrap(notificationApi.markAllRead());
      load(page, unreadOnly);
    } catch (e) {
      setError(errorText(e));
    }
  };

  return (
    <View style={s.container}>
      <ScrollView contentContainerStyle={s.scroll}>
        <View style={s.content}>
          <Text style={s.heading}>Thông báo</Text>
          <View style={s.row}>
            <Chip label="Tất cả" active={!unreadOnly} onPress={() => { setUnreadOnly(false); setPage(1); }} />
            <Chip label="Chưa đọc" active={unreadOnly} onPress={() => { setUnreadOnly(true); setPage(1); }} />
            <Button title="Đánh dấu đã đọc tất cả" variant="outline" size="sm" onPress={readAll} />
          </View>
          <View style={s.gap} />
          {error ? <Text style={s.error}>{error}</Text> : null}
          {loading ? <ActivityIndicator color={colors.primary} /> : null}
          {!loading && items.length === 0 ? <Text style={s.secondary}>Không có thông báo nào.</Text> : null}
          {items.map((n) => (
            <TouchableOpacity
              key={n.staffNotificationId}
              style={[s.item, !n.read && s.itemUnread]}
              onPress={() => open(n)}
              accessibilityRole="button"
            >
              <Text style={s.title}>{notificationTitle(n)}</Text>
              {n.content ? <Text style={s.text}>{n.content}</Text> : null}
              <Text style={s.secondary}>{formatDay(n.createdAt)}</Text>
            </TouchableOpacity>
          ))}
          {totalPages > 1 ? (
            <View style={s.spread}>
              <Button title="Trang trước" variant="outline" disabled={page <= 1} onPress={() => setPage(page - 1)} />
              <Text style={s.secondary}>
                {page}/{totalPages}
              </Text>
              <Button title="Trang sau" variant="outline" disabled={page >= totalPages} onPress={() => setPage(page + 1)} />
            </View>
          ) : null}
        </View>
      </ScrollView>
    </View>
  );
};
