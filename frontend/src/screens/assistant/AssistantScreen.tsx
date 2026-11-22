import React from 'react';
import { View, Text, StyleSheet } from 'react-native';
import type { NativeStackScreenProps } from '@react-navigation/native-stack';
import { colors, spacing, typography } from '../../theme';
import { AssistantChatBox } from '../../components/assistant/AssistantChatBox';
import type { RootStackParamList } from '../../types';

type Props = NativeStackScreenProps<RootStackParamList, 'Assistant'>;

export const AssistantScreen: React.FC<Props> = ({ route }) => (
  <View style={styles.container}>
    <View style={styles.content}>
      <Text style={styles.title}>Trợ lý hỏi đáp</Text>
      <AssistantChatBox medicalExaminationId={route.params?.medicalExaminationId} />
    </View>
  </View>
);

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: colors.background, padding: spacing.lg },
  content: { flex: 1, width: '100%', maxWidth: 960, alignSelf: 'center' },
  title: { ...typography.h2, color: colors.text, marginBottom: spacing.sm },
});
