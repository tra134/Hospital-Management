import React, { useMemo, useState } from 'react';
import {
  View,
  Text,
  TextInput,
  Modal,
  Pressable,
  FlatList,
  ActivityIndicator,
  StyleSheet,
  ViewStyle,
  KeyboardAvoidingView,
  Platform,
  useWindowDimensions,
} from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { colors, borderRadius, typography, spacing } from '../../theme';
import { removeDiacritics } from '../../utils/validation';

export interface SelectOption {
  id: number | string;
  label: string;
}

interface SelectSheetProps {
  label?: string;
  placeholder?: string;
  /** Sheet header; defaults to `label`. */
  title?: string;
  options: SelectOption[];
  value: number | string | null;
  onSelect: (option: SelectOption) => void;
  /** Shown in the field when `value` is not (yet) in `options`. */
  displayValue?: string;
  loading?: boolean;
  disabled?: boolean;
  error?: string;
  searchPlaceholder?: string;
  emptyText?: string;
  containerStyle?: ViewStyle;
}

export const SelectSheet: React.FC<SelectSheetProps> = ({
  label,
  placeholder = 'Chọn',
  title,
  options,
  value,
  onSelect,
  displayValue,
  loading = false,
  disabled = false,
  error,
  searchPlaceholder = 'Tìm kiếm',
  emptyText = 'Không có dữ liệu',
  containerStyle,
}) => {
  const { height } = useWindowDimensions();
  const [open, setOpen] = useState(false);
  const [query, setQuery] = useState('');

  const selected = value === null ? undefined : options.find((o) => o.id === value);
  const shownText = selected?.label ?? (value !== null ? displayValue : undefined);

  const filtered = useMemo(() => {
    const q = removeDiacritics(query.trim());
    if (!q) return options;
    return options.filter((o) => removeDiacritics(o.label).includes(q));
  }, [options, query]);

  const close = () => {
    setOpen(false);
    setQuery('');
  };

  const choose = (option: SelectOption) => {
    onSelect(option);
    close();
  };

  return (
    <View style={[styles.container, containerStyle]}>
      {label ? <Text style={styles.label}>{label}</Text> : null}
      <Pressable
        onPress={() => setOpen(true)}
        disabled={disabled}
        accessibilityRole="button"
        accessibilityLabel={label ?? placeholder}
        accessibilityState={{ disabled }}
        style={[styles.field, error ? styles.errorBorder : null, disabled && styles.disabled]}
      >
        <Text style={[styles.value, !shownText && styles.placeholder]} numberOfLines={1}>
          {shownText || placeholder}
        </Text>
        {loading && !open ? (
          <ActivityIndicator size="small" color={colors.primary} />
        ) : (
          <Ionicons name="chevron-down" size={20} color={colors.textLight} />
        )}
      </Pressable>
      {error ? <Text style={styles.errorText}>{error}</Text> : null}

      <Modal visible={open} transparent animationType="slide" onRequestClose={close}>
        <KeyboardAvoidingView
          style={styles.backdrop}
          behavior={Platform.OS === 'ios' ? 'padding' : undefined}
        >
          <Pressable
            style={StyleSheet.absoluteFill}
            onPress={close}
            accessibilityRole="button"
            accessibilityLabel="Đóng"
          />
          <View style={[styles.sheet, { maxHeight: height * 0.7 }]}>
            <View style={styles.header}>
              <Text style={styles.title} numberOfLines={1}>
                {title ?? label ?? placeholder}
              </Text>
              <Pressable
                onPress={close}
                hitSlop={8}
                accessibilityRole="button"
                accessibilityLabel="Đóng"
              >
                <Ionicons name="close" size={24} color={colors.textSecondary} />
              </Pressable>
            </View>
            <View style={styles.search}>
              <Ionicons name="search" size={18} color={colors.textLight} />
              <TextInput
                value={query}
                onChangeText={setQuery}
                placeholder={searchPlaceholder}
                placeholderTextColor={colors.textLight}
                style={styles.searchInput}
                autoCorrect={false}
              />
            </View>
            {loading ? (
              <ActivityIndicator style={styles.state} color={colors.primary} />
            ) : (
              <FlatList
                data={filtered}
                keyExtractor={(item) => String(item.id)}
                keyboardShouldPersistTaps="handled"
                style={styles.list}
                renderItem={({ item }) => {
                  const active = item.id === value;
                  return (
                    <Pressable
                      onPress={() => choose(item)}
                      accessibilityRole="button"
                      accessibilityState={{ selected: active }}
                      style={[styles.row, active && styles.rowActive]}
                    >
                      <Text style={[styles.rowText, active && styles.rowTextActive]}>{item.label}</Text>
                      {active ? <Ionicons name="checkmark" size={20} color={colors.primary} /> : null}
                    </Pressable>
                  );
                }}
                ListEmptyComponent={<Text style={styles.empty}>{emptyText}</Text>}
              />
            )}
          </View>
        </KeyboardAvoidingView>
      </Modal>
    </View>
  );
};

const styles = StyleSheet.create({
  container: { marginBottom: spacing.md },
  label: {
    ...typography.bodySmall,
    color: colors.textSecondary,
    marginBottom: spacing.xs,
    fontWeight: '500',
  },
  field: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: spacing.sm,
    backgroundColor: colors.surfaceAlt,
    borderRadius: borderRadius.md,
    borderWidth: 1.5,
    borderColor: colors.border,
    paddingVertical: spacing.md - 2,
    paddingHorizontal: spacing.md,
  },
  errorBorder: { borderColor: colors.error },
  disabled: { opacity: 0.5 },
  value: { flex: 1, ...typography.body, color: colors.text },
  placeholder: { color: colors.textLight },
  errorText: { ...typography.caption, color: colors.error, marginTop: spacing.xs },
  backdrop: { flex: 1, justifyContent: 'flex-end', backgroundColor: colors.overlay },
  sheet: {
    width: '100%',
    maxWidth: 960,
    alignSelf: 'center',
    backgroundColor: colors.surface,
    borderTopLeftRadius: borderRadius.xl,
    borderTopRightRadius: borderRadius.xl,
    paddingTop: spacing.md,
    paddingBottom: spacing.lg,
  },
  header: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: spacing.lg,
    marginBottom: spacing.sm,
  },
  title: { ...typography.h3, color: colors.text, flex: 1, marginRight: spacing.sm },
  search: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: spacing.sm,
    marginHorizontal: spacing.lg,
    marginBottom: spacing.sm,
    paddingHorizontal: spacing.md,
    backgroundColor: colors.surfaceAlt,
    borderRadius: borderRadius.md,
    borderWidth: 1,
    borderColor: colors.border,
  },
  searchInput: { flex: 1, paddingVertical: spacing.sm + 2, ...typography.body, color: colors.text },
  list: { flexGrow: 0 },
  row: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingVertical: spacing.md - 4,
    paddingHorizontal: spacing.lg,
    borderBottomWidth: 1,
    borderBottomColor: colors.borderLight,
  },
  rowActive: { backgroundColor: colors.surfaceAlt },
  rowText: { ...typography.body, color: colors.text, flex: 1 },
  rowTextActive: { color: colors.primary, fontWeight: '600' },
  state: { marginVertical: spacing.lg },
  empty: {
    ...typography.bodySmall,
    color: colors.textSecondary,
    textAlign: 'center',
    marginVertical: spacing.lg,
  },
});
