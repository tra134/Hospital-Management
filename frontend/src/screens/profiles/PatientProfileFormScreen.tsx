import React, { useEffect, useState } from 'react';
import { View, Text, ScrollView, StyleSheet, Pressable, ActivityIndicator } from 'react-native';
import { RouteProp, useNavigation, useRoute } from '@react-navigation/native';
import { colors, spacing, typography } from '../../theme';
import { Input } from '../../components/common/Input';
import { Button } from '../../components/common/Button';
import { Card } from '../../components/common/Card';
import { patientApi, addressApi } from '../../services/api';
import type { PatientProfileForm, RootNavigation, RootStackParamList } from '../../types';

const PHONE_REGEX = /^0\d{9}$/;

interface Option { id: number; label: string; }
interface Chosen { id: number; label: string; }

const OptionList: React.FC<{ options: Option[]; onSelect: (o: Option) => void }> = ({
  options,
  onSelect,
}) => (
  <ScrollView style={styles.list} nestedScrollEnabled keyboardShouldPersistTaps="handled">
    {options.map((o) => (
      <Pressable key={o.id} onPress={() => onSelect(o)} style={styles.row}>
        <Text style={styles.text}>{o.label}</Text>
      </Pressable>
    ))}
  </ScrollView>
);

const Choice: React.FC<{
  label: string;
  chosen: Chosen | null;
  options: Option[];
  onSelect: (o: Option) => void;
  onReset: () => void;
}> = ({ label, chosen, options, onSelect, onReset }) => (
  <View style={styles.choice}>
    <Text style={styles.label}>{label}</Text>
    {chosen ? (
      <View style={styles.chosen}>
        <Text style={styles.text}>{chosen.label}</Text>
        <Pressable onPress={onReset}>
          <Text style={styles.link}>Chọn lại</Text>
        </Pressable>
      </View>
    ) : options.length === 0 ? (
      <ActivityIndicator color={colors.primary} />
    ) : (
      <OptionList options={options} onSelect={onSelect} />
    )}
  </View>
);

const toDisplayDate = (iso: string) => {
  const [y, m, d] = iso.split('-');
  return d && m && y ? `${d}/${m}/${y}` : iso;
};

// Returns YYYY-MM-DD for a real calendar date written as DD/MM/YYYY, otherwise null.
const toIsoDate = (value: string) => {
  const match = /^(\d{2})\/(\d{2})\/(\d{4})$/.exec(value.trim());
  if (!match) return null;
  const [, d, m, y] = match;
  const date = new Date(Number(y), Number(m) - 1, Number(d));
  if (date.getFullYear() !== Number(y) || date.getMonth() !== Number(m) - 1 || date.getDate() !== Number(d))
    return null;
  return `${y}-${m}-${d}`;
};

export const PatientProfileFormScreen: React.FC = () => {
  const navigation = useNavigation<RootNavigation>();
  const route = useRoute<RouteProp<RootStackParamList, 'PatientProfileForm'>>();
  const profile = route.params?.profile;

  const [fullName, setFullName] = useState(profile?.fullName ?? '');
  const [phoneNumber, setPhoneNumber] = useState(profile?.phoneNumber ?? '');
  const [dateOfBirth, setDateOfBirth] = useState(profile ? toDisplayDate(profile.dateOfBirth) : '');
  const [email, setEmail] = useState(profile?.email ?? '');
  const [identityNumber, setIdentityNumber] = useState(profile?.identityNumber ?? '');
  const [streetName, setStreetName] = useState(profile?.streetName ?? '');
  const [gender, setGender] = useState<0 | 1 | null>(
    profile?.gender === 'MALE' ? 0 : profile?.gender === 'FEMALE' ? 1 : null
  );

  const [nations, setNations] = useState<Option[]>([]);
  const [provinces, setProvinces] = useState<Option[]>([]);
  const [districts, setDistricts] = useState<Option[]>([]);
  const [wards, setWards] = useState<Option[]>([]);
  const [nation, setNation] = useState<Chosen | null>(null);
  const [province, setProvince] = useState<Chosen | null>(null);
  const [district, setDistrict] = useState<Chosen | null>(null);
  const [ward, setWard] = useState<Chosen | null>(null);

  const [loading, setLoading] = useState(false);
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [formError, setFormError] = useState('');

  useEffect(() => {
    const loadLists = async () => {
      try {
        const [n, p] = await Promise.all([addressApi.nations(), addressApi.provinces()]);
        if (n.success) setNations((n.data ?? []).map((x) => ({ id: x.nationId, label: x.nationName })));
        if (p.success) setProvinces((p.data ?? []).map((x) => ({ id: x.provinceId, label: x.provinceName })));
        if (!n.success || !p.success) setFormError(n.success ? p.message : n.message);
      } catch (e) {
        setFormError(e instanceof Error ? e.message : 'Không thể tải danh sách địa chỉ');
      }
    };
    loadLists();
  }, []);

  const chooseProvince = async (o: Option) => {
    setProvince(o);
    setDistricts([]);
    try {
      const r = await addressApi.districts(o.id);
      if (r.success) setDistricts((r.data ?? []).map((x) => ({ id: x.districtId, label: x.districtName })));
      else setFormError(r.message);
    } catch (e) {
      setFormError(e instanceof Error ? e.message : 'Không thể tải danh sách quận/huyện');
    }
  };

  const chooseDistrict = async (o: Option) => {
    setDistrict(o);
    setWards([]);
    try {
      const r = await addressApi.wards(o.id);
      if (r.success) setWards((r.data ?? []).map((x) => ({ id: x.wardId, label: x.wardName })));
      else setFormError(r.message);
    } catch (e) {
      setFormError(e instanceof Error ? e.message : 'Không thể tải danh sách phường/xã');
    }
  };

  const resetProvince = () => {
    setProvince(null);
    setDistrict(null);
    setWard(null);
  };

  const resetDistrict = () => {
    setDistrict(null);
    setWard(null);
  };

  const validate = () => {
    const newErrors: Record<string, string> = {};
    if (!fullName.trim()) newErrors.fullName = 'Vui lòng nhập họ tên';
    if (!phoneNumber.trim()) newErrors.phoneNumber = 'Vui lòng nhập số điện thoại';
    else if (phoneNumber !== profile?.phoneNumber && !PHONE_REGEX.test(phoneNumber))
      newErrors.phoneNumber = 'Số điện thoại không hợp lệ (ví dụ: 0912345678)';
    if (!dateOfBirth.trim()) newErrors.dateOfBirth = 'Vui lòng nhập ngày sinh';
    else if (!toIsoDate(dateOfBirth)) newErrors.dateOfBirth = 'Ngày sinh không hợp lệ (DD/MM/YYYY)';
    if (gender === null) newErrors.gender = 'Vui lòng chọn giới tính';
    if (!ward) newErrors.ward = 'Vui lòng chọn phường/xã';
    if (!streetName.trim()) newErrors.streetName = 'Vui lòng nhập số nhà, tên đường';
    setErrors(newErrors);
    return Object.keys(newErrors).length === 0;
  };

  const handleSubmit = async () => {
    setFormError('');
    if (!validate() || gender === null || !ward) return;
    const form: PatientProfileForm = {
      fullName: fullName.trim(),
      phoneNumber: phoneNumber.trim(),
      dateOfBirth: toIsoDate(dateOfBirth) as string,
      gender,
      wardId: ward.id,
      streetName: streetName.trim(),
    };
    if (email.trim()) form.email = email.trim();
    if (identityNumber.trim()) form.identityNumber = identityNumber.trim();
    if (nation) form.nationId = nation.id;

    setLoading(true);
    try {
      const response = profile
        ? await patientApi.update(profile.patientProfileId, form)
        : await patientApi.create(form);
      if (response.success) navigation.goBack();
      else setFormError(response.message);
    } catch (e) {
      setFormError(e instanceof Error ? e.message : 'Không thể lưu hồ sơ. Vui lòng thử lại.');
    } finally {
      setLoading(false);
    }
  };

  const currentAddress = profile
    ? [profile.streetName, profile.wardName, profile.districtName, profile.provinceName]
        .filter(Boolean)
        .join(', ')
    : '';

  return (
    <View style={styles.container}>
      <ScrollView contentContainerStyle={styles.scroll} keyboardShouldPersistTaps="handled">
        <View style={styles.content}>
          <Card>
            <Text style={styles.title}>{profile ? 'Sửa hồ sơ bệnh nhân' : 'Tạo hồ sơ bệnh nhân'}</Text>
            <Input label="Họ và tên" value={fullName} onChangeText={setFullName} error={errors.fullName} />
            <Input
              label="Số điện thoại"
              value={phoneNumber}
              onChangeText={setPhoneNumber}
              error={errors.phoneNumber}
              keyboardType="phone-pad"
            />
            <Input
              label="Ngày sinh (DD/MM/YYYY)"
              value={dateOfBirth}
              onChangeText={setDateOfBirth}
              error={errors.dateOfBirth}
            />
            <Text style={styles.label}>Giới tính</Text>
            <View style={styles.genders}>
              <Button
                title="Nam"
                variant={gender === 0 ? 'primary' : 'outline'}
                onPress={() => setGender(0)}
              />
              <Button
                title="Nữ"
                variant={gender === 1 ? 'primary' : 'outline'}
                onPress={() => setGender(1)}
              />
            </View>
            {errors.gender ? <Text style={styles.error}>{errors.gender}</Text> : null}
            <Input
              label="Email (không bắt buộc)"
              value={email}
              onChangeText={setEmail}
              keyboardType="email-address"
              autoCapitalize="none"
            />
            <Input
              label="Số CCCD (không bắt buộc)"
              value={identityNumber}
              onChangeText={setIdentityNumber}
              keyboardType="number-pad"
            />
            <Choice
              label="Quốc tịch (không bắt buộc)"
              chosen={nation}
              options={nations}
              onSelect={setNation}
              onReset={() => setNation(null)}
            />
            {profile ? (
              <View style={styles.choice}>
                <Text style={styles.text}>Địa chỉ hiện tại: {currentAddress}</Text>
                <Text style={styles.note}>Vui lòng chọn lại địa chỉ</Text>
              </View>
            ) : null}
            <Choice
              label="Tỉnh/Thành phố"
              chosen={province}
              options={provinces}
              onSelect={chooseProvince}
              onReset={resetProvince}
            />
            {province ? (
              <Choice
                label="Quận/Huyện"
                chosen={district}
                options={districts}
                onSelect={chooseDistrict}
                onReset={resetDistrict}
              />
            ) : null}
            {district ? (
              <Choice
                label="Phường/Xã"
                chosen={ward}
                options={wards}
                onSelect={setWard}
                onReset={() => setWard(null)}
              />
            ) : null}
            {errors.ward ? <Text style={styles.error}>{errors.ward}</Text> : null}
            <Input
              label="Số nhà, tên đường"
              value={streetName}
              onChangeText={setStreetName}
              error={errors.streetName}
            />
            {formError ? <Text style={styles.error}>{formError}</Text> : null}
            <View style={styles.action}>
              <Button title="Lưu" onPress={handleSubmit} loading={loading} disabled={loading} />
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
  title: { ...typography.h2, color: colors.text, marginBottom: spacing.lg },
  label: {
    ...typography.bodySmall,
    color: colors.textSecondary,
    marginBottom: spacing.xs,
    fontWeight: '500',
  },
  text: { ...typography.body, color: colors.text },
  note: { ...typography.bodySmall, color: colors.textSecondary, marginTop: spacing.xs },
  link: { ...typography.body, color: colors.primary },
  error: { ...typography.bodySmall, color: colors.error, marginBottom: spacing.md },
  genders: { flexDirection: 'row', gap: spacing.sm, marginBottom: spacing.md },
  choice: { marginBottom: spacing.md },
  chosen: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center' },
  list: { borderWidth: 1, borderColor: colors.border, borderRadius: 8, maxHeight: 240, overflow: 'hidden' },
  row: { padding: spacing.md - 4, borderBottomWidth: 1, borderBottomColor: colors.borderLight },
  action: { marginTop: spacing.md, alignSelf: 'flex-start' },
});
