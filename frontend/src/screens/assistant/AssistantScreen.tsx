import React from 'react';
import { View, Text, StyleSheet } from 'react-native';
import type { NativeStackScreenProps } from '@react-navigation/native-stack';
import { Ionicons } from '@expo/vector-icons';
import { colors, spacing, typography } from '../../theme';
import { AssistantChatBox } from '../../components/assistant/AssistantChatBox';
import type { RootStackParamList } from '../../types';

type Props = NativeStackScreenProps<RootStackParamList, 'Assistant'>;

export const AssistantScreen: React.FC<Props> = ({ route }) => (
  <View style={styles.container}>
    <View style={styles.content}>
      <View style={styles.titleRow}>
        <Ionicons name="sparkles-outline" size={28} color={colors.primary} />
        <Text style={styles.title}>Trợ lý hỏi đáp</Text>
      </View>
      <AssistantChatBox medicalExaminationId={route.params?.medicalExaminationId} />
    </View>
  </View>
);

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: colors.background, padding: spacing.lg },
  content: { flex: 1, width: '100%', maxWidth: 960, alignSelf: 'center' },
  titleRow: { flexDirection: 'row', alignItems: 'center', gap: spacing.sm, marginBottom: spacing.sm },
  title: { ...typography.h2, color: colors.text },
});
