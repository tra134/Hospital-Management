import React from 'react';
import { View, Text, ScrollView, StyleSheet } from 'react-native';
import { colors, spacing, typography } from '../../theme';
import { Button } from '../../components/common/Button';
import { Card } from '../../components/common/Card';
import { useNavigation } from '@react-navigation/native';
import type { RootNavigation } from '../../types';
import { useAuth } from '../../context/AuthContext';

export const AccountScreen: React.FC = () => {
  const navigation = useNavigation<RootNavigation>();
  const { user } = useAuth();
  if (!user) return null;

  return (
    <View style={styles.container}>
      <ScrollView contentContainerStyle={styles.scroll}>
        <View style={styles.content}>
          <Card>
            <Text style={styles.title}>{user.fullName}</Text>
            {user.phoneNumber ? (
              <Text style={styles.text}>Số điện thoại: {user.phoneNumber}</Text>
            ) : null}
            <View style={styles.action}>
              <Button
                title="Hồ sơ bệnh nhân"
                onPress={() => navigation.navigate('PatientProfiles')}
              />
            </View>
            <View style={styles.action}>
              <Button
                title="Hồ sơ khám bệnh"
                onPress={() => navigation.navigate('MedicalRecords')}
              />
            </View>
            <View style={styles.action}>
              <Button
                title="Đổi mật khẩu"
                variant="outline"
                onPress={() => navigation.navigate('ChangePassword')}
              />
            </View>
          </Card>
        </View>
      </ScrollView>
    </View>
  );
};

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: colors.background },
  scroll: { padding: spacing.lg },
  content: { width: '100%', maxWidth: 960, alignSelf: 'center' },
  title: { ...typography.h2, color: colors.text, marginBottom: spacing.sm },
  text: { ...typography.body, color: colors.text, marginBottom: spacing.xs },
  action: { marginTop: spacing.lg, alignSelf: 'flex-start' },
});
