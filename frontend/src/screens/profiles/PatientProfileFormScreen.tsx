import React, { useEffect, useRef, useState } from 'react';
import { View, Text, ScrollView, StyleSheet } from 'react-native';
import { RouteProp, useNavigation, useRoute } from '@react-navigation/native';
import { colors, spacing, typography } from '../../theme';
import { Input } from '../../components/common/Input';
import { Button } from '../../components/common/Button';
import { Card } from '../../components/common/Card';
import { SelectSheet } from '../../components/common/SelectSheet';
import { patientApi, addressApi } from '../../services/api';
import {
  removeDiacritics,
  toIsoDate,
  validateDateOfBirth,
  validateEmail,
  validateFullName,
  validateIdentityNumber,
  validatePhone,
  validateRequired,
} from '../../utils/validation';
import type { PatientProfileForm, RootNavigation, RootStackParamList } from '../../types';

interface Option { id: number; label: string; }

type TextField = 'fullName' | 'phoneNumber' | 'dateOfBirth' | 'email' | 'identityNumber' | 'streetName';
type Values = Record<TextField, string>;
type Errors = Partial<Record<TextField | 'gender' | 'address', string>>;

const toDisplayDate = (iso: string) => {
  const [y, m, d] = iso.split('-');
  return d && m && y ? `${d}/${m}/${y}` : iso;
};

const sameName = (a: string, b: string | null | undefined) =>
  !!b && removeDiacritics(a.trim()) === removeDiacritics(b.trim());

export const PatientProfileFormScreen: React.FC = () => {
  const navigation = useNavigation<RootNavigation>();
  const route = useRoute<RouteProp<RootStackParamList, 'PatientProfileForm'>>();
  const profile = route.params?.profile;

  const [values, setValues] = useState<Values>({
    fullName: profile?.fullName ?? '',
    phoneNumber: profile?.phoneNumber ?? '',
    dateOfBirth: profile ? toDisplayDate(profile.dateOfBirth) : '',
    email: profile?.email ?? '',
    identityNumber: profile?.identityNumber ?? '',
    streetName: profile?.streetName ?? '',
  });
  const [touched, setTouched] = useState<Partial<Record<TextField, boolean>>>({});
  const [gender, setGender] = useState<0 | 1 | null>(
    profile?.gender === 'MALE' ? 0 : profile?.gender === 'FEMALE' ? 1 : null
  );

  const [nations, setNations] = useState<Option[]>([]);
  const [provinces, setProvinces] = useState<Option[]>([]);
  const [districts, setDistricts] = useState<Option[]>([]);
  const [wards, setWards] = useState<Option[]>([]);
  const [listsLoading, setListsLoading] = useState(true);
  const [districtsLoading, setDistrictsLoading] = useState(false);
  const [wardsLoading, setWardsLoading] = useState(false);
  const [nation, setNation] = useState<Option | null>(null);
  const [province, setProvince] = useState<Option | null>(null);
  const [district, setDistrict] = useState<Option | null>(null);
  const [ward, setWard] = useState<Option | null>(null);

  const [loading, setLoading] = useState(false);
  const [errors, setErrors] = useState<Errors>({});
  const [formError, setFormError] = useState('');

  // Ignore stale district/ward responses after the user picks another province/district.
  const districtRequest = useRef(0);
  const wardRequest = useRef(0);
  // Stops pre-filling an existing profile's address once the user picks something themselves.
  const addressTouched = useRef(false);

  // Existing phone/CCCD values are accepted unchanged so older records stay editable.
  const validateField = (field: TextField, v: Values) => {
    switch (field) {
      case 'fullName':
        return validateFullName(v.fullName);
      case 'phoneNumber':
        if (profile && v.phoneNumber === profile.phoneNumber && v.phoneNumber.trim()) return '';
        return validatePhone(v.phoneNumber.trim());
      case 'dateOfBirth':
        return validateDateOfBirth(v.dateOfBirth);
      case 'email':
        return validateEmail(v.email);
      case 'identityNumber':
        if (profile?.identityNumber && v.identityNumber === profile.identityNumber) return '';
        return validateIdentityNumber(v.identityNumber);
      case 'streetName':
        return validateRequired(v.streetName, 'Vui lòng nhập số nhà, tên đường');
    }
  };

  const showFieldError = (field: TextField, v: Values) =>
    setErrors((prev) => ({ ...prev, [field]: validateField(field, v) || undefined }));

  const change = (field: TextField, value: string) => {
    const next = { ...values, [field]: value };
    setValues(next);
    setTouched((prev) => ({ ...prev, [field]: true }));
    showFieldError(field, next);
  };

  const blur = (field: TextField) => {
    setTouched((prev) => ({ ...prev, [field]: true }));
    showFieldError(field, values);
  };

  const loadDistricts = async (provinceId: number) => {
    const request = ++districtRequest.current;
    setDistrictsLoading(true);
    try {
      const r = await addressApi.districts(provinceId);
      if (request !== districtRequest.current) return null;
      if (r.success) {
        const list = (r.data ?? []).map((x) => ({ id: x.districtId, label: x.districtName }));
        setDistricts(list);
        return list;
      }
      setFormError(r.message);
    } catch (e) {
      if (request === districtRequest.current)
        setFormError(e instanceof Error ? e.message : 'Không thể tải danh sách quận/huyện');
    } finally {
      if (request === districtRequest.current) setDistrictsLoading(false);
    }
    return null;
  };

  const loadWards = async (districtId: number) => {
    const request = ++wardRequest.current;
    setWardsLoading(true);
    try {
      const r = await addressApi.wards(districtId);
      if (request !== wardRequest.current) return null;
      if (r.success) {
        const list = (r.data ?? []).map((x) => ({ id: x.wardId, label: x.wardName }));
        setWards(list);
        return list;
      }
      setFormError(r.message);
    } catch (e) {
      if (request === wardRequest.current)
        setFormError(e instanceof Error ? e.message : 'Không thể tải danh sách phường/xã');
    } finally {
      if (request === wardRequest.current) setWardsLoading(false);
    }
    return null;
  };

  useEffect(() => {
    const loadLists = async () => {
      try {
        const [n, p] = await Promise.all([addressApi.nations(), addressApi.provinces()]);
        const nationList = n.success ? (n.data ?? []).map((x) => ({ id: x.nationId, label: x.nationName })) : [];
        const provinceList = p.success
          ? (p.data ?? []).map((x) => ({ id: x.provinceId, label: x.provinceName }))
          : [];
        setNations(nationList);
        setProvinces(provinceList);
        if (!n.success || !p.success) setFormError(n.success ? p.message : n.message);
        setListsLoading(false);
        if (profile) await prefillAddress(nationList, provinceList);
      } catch (e) {
        setFormError(e instanceof Error ? e.message : 'Không thể tải danh sách địa chỉ');
        setListsLoading(false);
      }
    };

    // Matches the profile's stored names against the lists so an unchanged address can be saved as is.
    const prefillAddress = async (nationList: Option[], provinceList: Option[]) => {
      const n = nationList.find((o) => sameName(o.label, profile?.nationName));
      if (n) setNation((current) => current ?? n);
      const p = provinceList.find((o) => sameName(o.label, profile?.provinceName));
      if (!p || addressTouched.current) return;
      setProvince(p);
      const districtList = await loadDistricts(p.id);
      const d = districtList?.find((o) => sameName(o.label, profile?.districtName));
      if (!d || addressTouched.current) return;
      setDistrict(d);
      const wardList = await loadWards(d.id);
      const w = wardList?.find((o) => sameName(o.label, profile?.wardName));
      if (!w || addressTouched.current) return;
      setWard(w);
    };

    loadLists();
  }, []);

  const chooseProvince = (o: { id: number | string; label: string }) => {
    addressTouched.current = true;
    if (province?.id === o.id) return;
    setProvince({ id: Number(o.id), label: o.label });
    setDistrict(null);
    setWard(null);
    setDistricts([]);
    setWards([]);
    wardRequest.current++;
    setWardsLoading(false);
    setErrors((prev) => ({ ...prev, address: undefined }));
    loadDistricts(Number(o.id));
  };

  const chooseDistrict = (o: { id: number | string; label: string }) => {
    addressTouched.current = true;
    if (district?.id === o.id) return;
    setDistrict({ id: Number(o.id), label: o.label });
    setWard(null);
    setWards([]);
    setErrors((prev) => ({ ...prev, address: undefined }));
    loadWards(Number(o.id));
  };

  const chooseWard = (o: { id: number | string; label: string }) => {
    addressTouched.current = true;
    setWard({ id: Number(o.id), label: o.label });
    setErrors((prev) => ({ ...prev, address: undefined }));
  };

  const chooseGender = (g: 0 | 1) => {
    setGender(g);
    setErrors((prev) => ({ ...prev, gender: undefined }));
  };

  const addressMessage = !province
    ? 'Vui lòng chọn tỉnh/thành phố'
    : !district
      ? 'Vui lòng chọn quận/huyện'
      : 'Vui lòng chọn phường/xã';

  const validate = () => {
    const newErrors: Errors = {};
    (Object.keys(values) as TextField[]).forEach((f) => {
      const message = validateField(f, values);
      if (message) newErrors[f] = message;
    });
    if (gender === null) newErrors.gender = 'Vui lòng chọn giới tính';
    if (!ward) newErrors.address = addressMessage;
    setTouched({
      fullName: true,
      phoneNumber: true,
      dateOfBirth: true,
      email: true,
      identityNumber: true,
      streetName: true,
    });
    setErrors(newErrors);
    return Object.keys(newErrors).length === 0;
  };

  const handleSubmit = async () => {
    setFormError('');
    if (!validate() || gender === null || !ward) return;
    const { fullName, phoneNumber, dateOfBirth, email, identityNumber, streetName } = values;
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

  const fieldError = (f: TextField) => (touched[f] ? errors[f] : undefined);

  return (
    <View style={styles.container}>
      <ScrollView contentContainerStyle={styles.scroll} keyboardShouldPersistTaps="handled">
        <View style={styles.content}>
          <Card>
            <Text style={styles.title}>{profile ? 'Sửa hồ sơ bệnh nhân' : 'Tạo hồ sơ bệnh nhân'}</Text>
            <Input
              label="Họ và tên"
              value={values.fullName}
              onChangeText={(v) => change('fullName', v)}
              onEndEditing={() => blur('fullName')}
              error={fieldError('fullName')}
            />
            <Input
              label="Số điện thoại"
              value={values.phoneNumber}
              onChangeText={(v) => change('phoneNumber', v)}
              onEndEditing={() => blur('phoneNumber')}
              error={fieldError('phoneNumber')}
              keyboardType="phone-pad"
            />
            <Input
              label="Ngày sinh (DD/MM/YYYY)"
              value={values.dateOfBirth}
              onChangeText={(v) => change('dateOfBirth', v)}
              onEndEditing={() => blur('dateOfBirth')}
              error={fieldError('dateOfBirth')}
            />
            <Text style={styles.label}>Giới tính</Text>
            <View style={styles.genders}>
              <Button
                title="Nam"
                variant={gender === 0 ? 'primary' : 'outline'}
                onPress={() => chooseGender(0)}
              />
              <Button
                title="Nữ"
                variant={gender === 1 ? 'primary' : 'outline'}
                onPress={() => chooseGender(1)}
              />
            </View>
            {errors.gender ? <Text style={styles.error}>{errors.gender}</Text> : null}
            <Input
              label="Email (không bắt buộc)"
              value={values.email}
              onChangeText={(v) => change('email', v)}
              onEndEditing={() => blur('email')}
              error={fieldError('email')}
              keyboardType="email-address"
              autoCapitalize="none"
            />
            <Input
              label="Số CCCD (không bắt buộc)"
              value={values.identityNumber}
              onChangeText={(v) => change('identityNumber', v)}
              onEndEditing={() => blur('identityNumber')}
              error={fieldError('identityNumber')}
              keyboardType="number-pad"
            />
            <SelectSheet
              label="Quốc tịch (không bắt buộc)"
              placeholder="Chọn quốc tịch"
              searchPlaceholder="Tìm quốc tịch"
              options={nations}
              value={nation?.id ?? null}
              onSelect={(o) => setNation({ id: Number(o.id), label: o.label })}
              loading={listsLoading}
            />
            {profile ? (
              <View style={styles.choice}>
                <Text style={styles.text}>Địa chỉ hiện tại: {currentAddress}</Text>
                {!ward ? <Text style={styles.note}>Vui lòng chọn lại địa chỉ</Text> : null}
              </View>
            ) : null}
            <SelectSheet
              label="Tỉnh/Thành phố"
              placeholder="Chọn tỉnh/thành phố"
              searchPlaceholder="Tìm tỉnh/thành phố"
              options={provinces}
              value={province?.id ?? null}
              displayValue={province?.label}
              onSelect={chooseProvince}
              loading={listsLoading}
              error={!province ? errors.address : undefined}
            />
            <SelectSheet
              label="Quận/Huyện"
              placeholder="Chọn quận/huyện"
              searchPlaceholder="Tìm quận/huyện"
              options={districts}
              value={district?.id ?? null}
              displayValue={district?.label}
              onSelect={chooseDistrict}
              loading={districtsLoading}
              disabled={!province}
              error={province && !district ? errors.address : undefined}
            />
            <SelectSheet
              label="Phường/Xã"
              placeholder="Chọn phường/xã"
              searchPlaceholder="Tìm phường/xã"
              options={wards}
              value={ward?.id ?? null}
              displayValue={ward?.label}
              onSelect={chooseWard}
              loading={wardsLoading}
              disabled={!district}
              error={province && district && !ward ? errors.address : undefined}
            />
            <Input
              label="Số nhà, tên đường"
              value={values.streetName}
              onChangeText={(v) => change('streetName', v)}
              onEndEditing={() => blur('streetName')}
              error={fieldError('streetName')}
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
  error: { ...typography.bodySmall, color: colors.error, marginBottom: spacing.md },
  genders: { flexDirection: 'row', gap: spacing.sm, marginBottom: spacing.md },
  choice: { marginBottom: spacing.md },
  action: { marginTop: spacing.md, alignSelf: 'flex-start' },
});
