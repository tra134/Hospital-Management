import React, { useState } from 'react';
import { View, Text, Pressable, StyleSheet, useWindowDimensions } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { Ionicons } from '@expo/vector-icons';
import { colors, spacing, borderRadius, typography, shadows } from '../../theme';
import { AssistantChatBox } from './AssistantChatBox';

interface AssistantBubbleProps {
  /** Hide the bubble and panel (e.g. on the full Assistant screen). The chat stays mounted. */
  hidden?: boolean;
}

const BUBBLE_SIZE = 56;
const WIDE_BREAKPOINT = 600;
const PANEL_WIDTH = 380;
const PANEL_HEIGHT = 560;

export const AssistantBubble: React.FC<AssistantBubbleProps> = ({ hidden = false }) => {
  const [open, setOpen] = useState(false);
  const insets = useSafeAreaInsets();
  const { width, height } = useWindowDimensions();
  const wide = width >= WIDE_BREAKPOINT;
  const right = insets.right + spacing.md;
  const bottom = insets.bottom + spacing.md;

  // Wide: panel floats above the bubble. Narrow: panel fills the screen and has its own close button.
  const panelPosition = wide
    ? {
        right,
        bottom: bottom + BUBBLE_SIZE + spacing.sm,
        width: PANEL_WIDTH,
        height: Math.min(PANEL_HEIGHT, height - bottom - BUBBLE_SIZE - insets.top - spacing.lg),
      }
    : {
        top: insets.top + spacing.sm,
        left: insets.left + spacing.sm,
        right: insets.right + spacing.sm,
        bottom: insets.bottom + spacing.sm,
      };

  return (
    <View pointerEvents="box-none" style={[StyleSheet.absoluteFill, styles.layer, hidden && styles.hidden]}>
      {/* Kept mounted while closed so the conversation survives toggling. */}
      <View testID="assistant-panel" style={[styles.panel, panelPosition, !open && styles.hidden]}>
        <View style={styles.header}>
          <Text style={styles.title}>Trợ lý Hospital Management</Text>
          <Pressable accessibilityLabel="Đóng trợ lý" onPress={() => setOpen(false)} hitSlop={8}>
            <Ionicons name="close" size={22} color={colors.text} />
          </Pressable>
        </View>
        <View style={styles.body}>
          <AssistantChatBox />
        </View>
      </View>
      {wide || !open ? (
        <Pressable
          testID="assistant-bubble"
          accessibilityRole="button"
          accessibilityLabel={open ? 'Đóng trợ lý' : 'Mở trợ lý'}
          onPress={() => setOpen((v) => !v)}
          style={[styles.bubble, { right, bottom }]}
        >
          <Ionicons name={open ? 'close' : 'chatbubble-ellipses'} size={26} color={colors.white} />
        </Pressable>
      ) : null}
    </View>
  );
};

const styles = StyleSheet.create({
  layer: { zIndex: 1000, elevation: 1000 },
  hidden: { display: 'none' },
  bubble: {
    position: 'absolute',
    width: BUBBLE_SIZE,
    height: BUBBLE_SIZE,
    borderRadius: BUBBLE_SIZE / 2,
    backgroundColor: colors.primary,
    alignItems: 'center',
    justifyContent: 'center',
    ...shadows.lg,
  },
  panel: {
    position: 'absolute',
    backgroundColor: colors.background,
    borderRadius: borderRadius.lg,
    borderWidth: 1,
    borderColor: colors.border,
    overflow: 'hidden',
    ...shadows.lg,
  },
  header: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: spacing.md,
    paddingVertical: spacing.sm + 2,
    backgroundColor: colors.surface,
    borderBottomWidth: 1,
    borderBottomColor: colors.border,
  },
  title: { ...typography.button, color: colors.text, flex: 1 },
  body: { flex: 1, padding: spacing.sm },
});
