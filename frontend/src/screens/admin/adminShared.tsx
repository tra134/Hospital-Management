// Pieces shared by the admin list screens: a paged-list hook, the search bar, the pager and styles.
import React, { useCallback, useEffect, useRef, useState } from 'react';
import { View, Text, StyleSheet } from 'react-native';
import { colors, spacing, typography, borderRadius } from '../../theme';
import { Button } from '../../components/common/Button';
import { Input } from '../../components/common/Input';
import { pageCount } from '../../utils/admin';
import type { AdminPage } from '../../types';

export const errorText = (e: unknown, fallback = 'Đã có lỗi xảy ra') =>
  e instanceof Error && e.message ? e.message : fallback;

/**
 * Loads one page at a time. `filterKey` must change whenever the filters change;
 * the page then goes back to the first one. `page` is 0-based like the backend.
 */
export function useAdminList<T>(filterKey: string, load: (page: number) => Promise<AdminPage<T>>) {
  const [paging, setPaging] = useState({ key: filterKey, page: 0 });
  const page = paging.key === filterKey ? paging.page : 0;
  const [data, setData] = useState<AdminPage<T>>({ items: [], total: 0 });
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [version, setVersion] = useState(0);
  const loadRef = useRef(load);
  loadRef.current = load;

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError('');
    loadRef
      .current(page)
      .then((result) => {
        if (active) setData(result);
      })
      .catch((e) => {
        if (active) setError(errorText(e, 'Không thể tải danh sách'));
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [filterKey, page, version]);

  const setPage = useCallback((next: number) => setPaging({ key: filterKey, page: next }), [filterKey]);
  const reload = useCallback(() => setVersion((v) => v + 1), []);

  /** Runs a change (create, delete, ...) and reloads the page; returns false on failure. */
  const run = useCallback(async (action: () => Promise<unknown>) => {
    setBusy(true);
    setError('');
    try {
      await action();
      setVersion((v) => v + 1);
      return true;
    } catch (e) {
      setError(errorText(e));
      return false;
    } finally {
      setBusy(false);
    }
  }, []);

  return { ...data, page, setPage, loading, busy, error, reload, run };
}

export const SearchBar: React.FC<{ placeholder: string; onSearch: (text: string) => void }> = ({
  placeholder,
  onSearch,
}) => {
  const [text, setText] = useState('');
  return (
    <View style={adminStyles.searchRow}>
      <Input
        value={text}
        onChangeText={setText}
        placeholder={placeholder}
        leftIcon="search-outline"
        returnKeyType="search"
        onSubmitEditing={() => onSearch(text.trim())}
        containerStyle={adminStyles.searchInput}
      />
      <Button title="Tìm" onPress={() => onSearch(text.trim())} />
    </View>
  );
};

export const Pagination: React.FC<{
  page: number;
  total: number;
  limit: number;
  onChange: (page: number) => void;
}> = ({ page, total, limit, onChange }) => {
  const pages = pageCount(total, limit);
  return (
    <View style={adminStyles.pager}>
      <Button title="Trước" size="sm" variant="outline" disabled={page <= 0} onPress={() => onChange(page - 1)} />
      <Text style={adminStyles.secondary}>
        Trang {Math.min(page + 1, pages)} / {pages} · {total} mục
      </Text>
      <Button
        title="Sau"
        size="sm"
        variant="outline"
        disabled={page + 1 >= pages}
        onPress={() => onChange(page + 1)}
      />
    </View>
  );
};

export const DeletedBadge: React.FC<{ deleted: boolean }> = ({ deleted }) => (
  <Text style={[adminStyles.badge, deleted ? adminStyles.badgeDeleted : adminStyles.badgeActive]}>
    {deleted ? 'Đã xoá' : 'Đang hoạt động'}
  </Text>
);

export const adminStyles = StyleSheet.create({
  container: { flex: 1, backgroundColor: colors.background },
  scroll: { padding: spacing.lg },
  content: { width: '100%', maxWidth: 960, alignSelf: 'center' },
  heading: { ...typography.h2, color: colors.text, marginBottom: spacing.md },
  filters: { flexDirection: 'row', flexWrap: 'wrap', gap: spacing.md },
  filter: { flexGrow: 1, flexBasis: 220 },
  searchRow: { flexDirection: 'row', alignItems: 'flex-start', gap: spacing.sm },
  searchInput: { flex: 1 },
  card: { marginBottom: spacing.md },
  rowBetween: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', gap: spacing.sm },
  title: { ...typography.h3, color: colors.text, flexShrink: 1 },
  text: { ...typography.body, color: colors.text, marginTop: spacing.xs },
  secondary: { ...typography.bodySmall, color: colors.textSecondary },
  actions: { flexDirection: 'row', flexWrap: 'wrap', gap: spacing.sm, marginTop: spacing.md },
  flex: { flex: 1 },
  memberRow: { flexDirection: 'row', alignItems: 'center', gap: spacing.sm, paddingVertical: spacing.sm },
  formTitle: { ...typography.h3, color: colors.text, marginBottom: spacing.sm },
  addRow: { flexDirection: 'row', flexWrap: 'wrap', gap: spacing.sm, marginBottom: spacing.md },
  formActions: { flexDirection: 'row', flexWrap: 'wrap', gap: spacing.sm },
  error: { ...typography.bodySmall, color: colors.error, marginBottom: spacing.md },
  loading: { marginVertical: spacing.lg },
  pager: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: spacing.md,
    marginVertical: spacing.md,
  },
  badge: {
    ...typography.caption,
    paddingHorizontal: spacing.sm,
    paddingVertical: 4,
    borderRadius: borderRadius.full,
    overflow: 'hidden',
  },
  badgeActive: { backgroundColor: colors.surfaceAlt, color: colors.primary },
  badgeDeleted: { backgroundColor: colors.errorSoft, color: colors.error },
});
