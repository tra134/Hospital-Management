import React, { useEffect, useState } from 'react';
import { View, Text, ScrollView, StyleSheet, Pressable, ActivityIndicator } from 'react-native';
import { useNavigation } from '@react-navigation/native';
import { colors, spacing, typography } from '../../theme';
import { Input } from '../../components/common/Input';
import { Button } from '../../components/common/Button';
import { Card } from '../../components/common/Card';
import { patientApi, addressApi } from '../../services/api';
import type { Gender, PatientProfile, RootNavigation } from '../../types';

const PHONE_REGEX = /^(0|\+84)\d{9}$/;
const OTP_REGEX = /^\d{6}$/;

interface Province { id: number; label: string; }

const formatDate = (iso: string) => {
  const [y, m, d] = iso.split('-');
  return d && m && y ? `${d}/${m}/${y}` : iso;
};

export const AddProfileScreen: React.FC = () => {
  const navigation = useNavigation<RootNavigation>();
  const [fullName, setFullName] = useState('');
  const [year, setYear] = useState('');
  const [gender, setGender] = useState<Gender | null>(null);
  const [provinces, setProvinces] = useState<Province[]>([]);
  const [province, setProvince] = useState<Province | null>(null);
  const [results, setResults] = useState<PatientProfile[] | null>(null);
  const [selected, setSelected] = useState<PatientProfile | null>(null);
  const [phone, setPhone] = useState('');
  const [otp, setOtp] = useState('');
  const [otpSent, setOtpSent] = useState(false);
  const [loading, setLoading] = useState(false);
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [formError, setFormError] = useState('');

  useEffect(() => {
    const loadProvinces = async () => {
      try {
        const r = await addressApi.provinces();
        if (r.success) setProvinces((r.data ?? []).map((x) => ({ id: x.provinceId, label: x.provinceName })));
        else setFormError(r.message);
      } catch (e) {
        setFormError(e instanceof Error ? e.message : 'Không thể tải danh sách tỉnh/thành phố');
      }
    };
    loadProvinces();
  }, []);

  const handleSearch = async () => {
    setFormError('');
    const newErrors: Record<string, string> = {};
    if (!fullName.trim()) newErrors.fullName = 'Vui lòng nhập họ tên';
    if (!/^\d{4}$/.test(year.trim())) newErrors.year = 'Năm sinh không hợp lệ';
    if (!province) newErrors.province = 'Vui lòng chọn tỉnh/thành phố';
    if (!gender) newErrors.gender = 'Vui lòng chọn giới tính';
    setErrors(newErrors);
    if (Object.keys(newErrors).length > 0 || !province || !gender) return;
    setLoading(true);
    try {
      const response = await patientApi.findByInfo(fullName.trim(), Number(year), province.id, gender);
      if (response.success) setResults(response.data ?? []);
      else setFormError(response.message);
    } catch (e) {
      setFormError(e instanceof Error ? e.message : 'Không thể tìm hồ sơ. Vui lòng thử lại.');
    } finally {
      setLoading(false);
    }
  };

  const handleSendOtp = async () => {
    setFormError('');
    if (!selected) return;
    if (!PHONE_REGEX.test(phone.trim())) {
      setErrors({ phone: 'Số điện thoại không hợp lệ (ví dụ: 0912345678)' });
      return;
    }
    setErrors({});
    setLoading(true);
    try {
      const response = await patientApi.sendOtp(selected.patientProfileId, phone.trim());
      if (response.success) setOtpSent(true);
      else setFormError(response.message);
    } catch (e) {
      setFormError(e instanceof Error ? e.message : 'Không thể gửi mã OTP. Vui lòng thử lại.');
    } finally {
      setLoading(false);
    }
  };

  const handleConfirm = async () => {
    setFormError('');
    if (!selected) return;
    if (!OTP_REGEX.test(otp.trim())) {
      setErrors({ otp: 'Mã OTP gồm 6 chữ số' });
      return;
    }
    setErrors({});
    setLoading(true);
    try {
      const response = await patientApi.addProfile(selected.patientProfileId, otp.trim());
      if (response.success) navigation.goBack();
      else setFormError(response.message);
    } catch (e) {
      setFormError(e instanceof Error ? e.message : 'Không thể thêm hồ sơ. Vui lòng thử lại.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <View style={styles.container}>
      <ScrollView contentContainerStyle={styles.scroll} keyboardShouldPersistTaps="handled">
        <View style={styles.content}>
          <Card>
            <Text style={styles.title}>Thêm hồ sơ đã có</Text>
            {!selected ? (
              <>
                <Input label="Họ và tên" value={fullName} onChangeText={setFullName} error={errors.fullName} />
                <Input
                  label="Năm sinh"
                  value={year}
                  onChangeText={setYear}
                  error={errors.year}
                  keyboardType="number-pad"
                />
                <Text style={styles.label}>Giới tính</Text>
                <View style={styles.genders}>
                  <Button
                    title="Nam"
                    variant={gender === 'MALE' ? 'primary' : 'outline'}
                    onPress={() => setGender('MALE')}
                  />
                  <Button
                    title="Nữ"
                    variant={gender === 'FEMALE' ? 'primary' : 'outline'}
                    onPress={() => setGender('FEMALE')}
                  />
                </View>
                {errors.gender ? <Text style={styles.error}>{errors.gender}</Text> : null}
                <Text style={styles.label}>Tỉnh/Thành phố</Text>
                {province ? (
                  <View style={styles.chosen}>
                    <Text style={styles.text}>{province.label}</Text>
                    <Pressable onPress={() => setProvince(null)}>
                      <Text style={styles.link}>Chọn lại</Text>
                    </Pressable>
                  </View>
                ) : provinces.length === 0 ? (
                  <ActivityIndicator color={colors.primary} />
                ) : (
                  <ScrollView style={styles.list} nestedScrollEnabled keyboardShouldPersistTaps="handled">
                    {provinces.map((o) => (
                      <Pressable key={o.id} onPress={() => setProvince(o)} style={styles.row}>
                        <Text style={styles.text}>{o.label}</Text>
                      </Pressable>
                    ))}
                  </ScrollView>
                )}
                {errors.province ? <Text style={styles.error}>{errors.province}</Text> : null}
                {formError ? <Text style={styles.error}>{formError}</Text> : null}
                <View style={styles.action}>
                  <Button title="Tìm hồ sơ" onPress={handleSearch} loading={loading} disabled={loading} />
                </View>
                {results !== null && results.length === 0 ? (
                  <Text style={styles.note}>Không tìm thấy hồ sơ phù hợp</Text>
                ) : null}
                {results?.map((p) => (
                  <Card key={p.patientProfileId} variant="outlined" style={styles.result}>
                    <Text style={styles.name}>{p.fullName}</Text>
                    {p.patientCode ? <Text style={styles.text}>Mã bệnh nhân: {p.patientCode}</Text> : null}
                    <Text style={styles.text}>Ngày sinh: {formatDate(p.dateOfBirth)}</Text>
                    <Text style={styles.text}>Số điện thoại: {p.phoneNumber}</Text>
                    <View style={styles.action}>
                      <Button title="Chọn" size="sm" onPress={() => setSelected(p)} />
                    </View>
                  </Card>
                ))}
              </>
            ) : (
              <>
                <Text style={styles.name}>{selected.fullName}</Text>
                {selected.patientCode ? (
                  <Text style={styles.text}>Mã bệnh nhân: {selected.patientCode}</Text>
                ) : null}
                <Text style={styles.text}>Ngày sinh: {formatDate(selected.dateOfBirth)}</Text>
                <View style={styles.gap} />
                <Input
                  label="Số điện thoại đã đăng ký với hồ sơ"
                  value={phone}
                  onChangeText={setPhone}
                  error={errors.phone}
                  keyboardType="phone-pad"
                />
                <Button
                  title={otpSent ? 'Gửi lại mã OTP' : 'Gửi mã OTP'}
                  variant={otpSent ? 'outline' : 'primary'}
                  onPress={handleSendOtp}
                  loading={loading}
                  disabled={loading}
                />
                {otpSent ? (
                  <>
                    <View style={styles.gap} />
                    <Input
                      label="Mã OTP (6 số)"
                      value={otp}
                      onChangeText={setOtp}
                      error={errors.otp}
                      keyboardType="number-pad"
                    />
                    <Button title="Xác nhận" onPress={handleConfirm} loading={loading} disabled={loading} />
                  </>
                ) : null}
                {formError ? <Text style={styles.error}>{formError}</Text> : null}
                <View style={styles.action}>
                  <Pressable
                    onPress={() => {
                      setSelected(null);
                      setOtpSent(false);
                      setOtp('');
                      setErrors({});
                      setFormError('');
                    }}
                  >
                    <Text style={styles.link}>Chọn hồ sơ khác</Text>
                  </Pressable>
                </View>
              </>
            )}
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
  title: { ...typography.h2, color: colors.text, marginBottom: spacing.lg },
  name: { ...typography.h3, color: colors.text, marginBottom: spacing.sm },
  label: {
    ...typography.bodySmall,
    color: colors.textSecondary,
    marginBottom: spacing.xs,
    fontWeight: '500',
  },
  text: { ...typography.body, color: colors.text, marginBottom: spacing.xs },
  note: { ...typography.body, color: colors.textSecondary, marginTop: spacing.md },
  link: { ...typography.body, color: colors.primary },
  error: { ...typography.bodySmall, color: colors.error, marginTop: spacing.sm },
  genders: { flexDirection: 'row', gap: spacing.sm, marginBottom: spacing.md },
  chosen: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center' },
  list: { borderWidth: 1, borderColor: colors.border, borderRadius: 8, maxHeight: 240, overflow: 'hidden' },
  row: { padding: spacing.md - 4, borderBottomWidth: 1, borderBottomColor: colors.borderLight },
  action: { marginTop: spacing.md, alignSelf: 'flex-start' },
  result: { marginTop: spacing.md },
  gap: { height: spacing.md },
});
