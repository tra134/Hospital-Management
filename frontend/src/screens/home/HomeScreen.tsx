import React, { useState } from 'react';
import { View, Text, ScrollView, StyleSheet, Image, TouchableOpacity, useWindowDimensions } from 'react-native';
import { useNavigation } from '@react-navigation/native';
import { LinearGradient } from 'expo-linear-gradient';
import { Ionicons } from '@expo/vector-icons';
import { colors, spacing, typography, borderRadius, shadows } from '../../theme';
import { Button } from '../../components/common/Button';
import { useAuth } from '../../context/AuthContext';
import { bookingApi } from '../../services/api';
import { canAccess } from '../../navigation/roleScreens';
import type { RootNavigation } from '../../types';

type IconName = keyof typeof Ionicons.glyphMap;

const MAX_WIDTH = 1100;
const PADDING = spacing.lg;
const GAP = spacing.md;

const HERO_IMAGE = 'https://images.unsplash.com/photo-1586773860418-d37222d8fce3?w=800&q=80';
const ABOUT_IMAGE = 'https://images.unsplash.com/photo-1519494026892-80bbd2d6fd0d?w=800&q=80';

const stats = [
  { value: '30+', label: 'Chuyên khoa' },
  { value: '250+', label: 'Bác sĩ, chuyên gia' },
  { value: '20', label: 'Năm kinh nghiệm' },
  { value: '1 triệu+', label: 'Lượt khám mỗi năm' },
];

const specialties = [
  {
    name: 'Nội tổng quát',
    description: 'Khám, tầm soát và điều trị các bệnh lý nội khoa thường gặp.',
    image: 'https://images.unsplash.com/photo-1581056771107-24ca5f033842?w=800&q=80',
  },
  {
    name: 'Nhi',
    description: 'Chăm sóc sức khỏe toàn diện cho trẻ từ sơ sinh đến tuổi dậy thì.',
    image: 'https://images.unsplash.com/photo-1632053002928-1919605ee6f7?w=800&q=80',
  },
  {
    name: 'Tim mạch',
    description: 'Chẩn đoán và theo dõi tăng huyết áp, rối loạn nhịp, bệnh mạch vành.',
    image: 'https://images.unsplash.com/photo-1530026405186-ed1f139313f8?w=800&q=80',
  },
  {
    name: 'Da liễu',
    description: 'Điều trị mụn, viêm da, dị ứng và chăm sóc da chuyên sâu.',
    image: 'https://images.unsplash.com/photo-1570172619644-dfd03ed5d881?w=800&q=80',
  },
  {
    name: 'Tai Mũi Họng',
    description: 'Khám và điều trị viêm xoang, viêm họng, các vấn đề về thính lực.',
    image: 'https://images.unsplash.com/photo-1638202993928-7267aad84c31?w=800&q=80',
  },
  {
    name: 'Mắt',
    description: 'Đo thị lực, khám tật khúc xạ và các bệnh lý về mắt.',
    image: 'https://images.unsplash.com/photo-1574258495973-f010dfbb5371?w=800&q=80',
  },
  {
    name: 'Sản phụ khoa',
    description: 'Theo dõi thai kỳ, khám phụ khoa định kỳ và tư vấn sức khỏe sinh sản.',
    image: 'https://images.unsplash.com/photo-1493894473891-10fc1e5dbd22?w=800&q=80',
  },
  {
    name: 'Răng Hàm Mặt',
    description: 'Khám răng tổng quát, điều trị sâu răng, nha chu và chỉnh nha.',
    image: 'https://images.unsplash.com/photo-1606811971618-4486d14f3f99?w=800&q=80',
  },
];

const steps: { title: string; description: string; icon: IconName }[] = [
  { title: 'Chọn chuyên khoa', description: 'Tìm chuyên khoa phù hợp với triệu chứng của bạn.', icon: 'medkit-outline' },
  { title: 'Chọn bác sĩ', description: 'Xem thông tin và lịch làm việc của từng bác sĩ.', icon: 'person-outline' },
  { title: 'Chọn ngày và buổi khám', description: 'Chọn khung giờ còn trống thuận tiện cho bạn.', icon: 'calendar-outline' },
  { title: 'Thanh toán, nhận phiếu khám', description: 'Thanh toán trực tuyến và nhận phiếu khám ngay.', icon: 'receipt-outline' },
];

const reasons: { title: string; description: string; icon: IconName }[] = [
  { title: 'Đội ngũ giàu kinh nghiệm', description: 'Bác sĩ được đào tạo bài bản, tận tâm với người bệnh.', icon: 'ribbon-outline' },
  { title: 'Trang thiết bị hiện đại', description: 'Hệ thống chẩn đoán hình ảnh và xét nghiệm đạt chuẩn.', icon: 'pulse-outline' },
  { title: 'Đặt lịch nhanh, ít chờ đợi', description: 'Chủ động chọn giờ khám, giảm thời gian xếp hàng.', icon: 'time-outline' },
  { title: 'Hồ sơ khám điện tử', description: 'Xem lại kết quả khám và đơn thuốc mọi lúc, mọi nơi.', icon: 'document-text-outline' },
];

const workingHours = [
  { day: 'Thứ Hai - Thứ Sáu', time: '07:00 - 17:00' },
  { day: 'Thứ Bảy', time: '07:00 - 12:00' },
  { day: 'Chủ Nhật, ngày lễ', time: 'Chỉ tiếp nhận cấp cứu' },
  { day: 'Khoa Cấp cứu', time: '24/7' },
];

const contacts: { label: string; value: string; icon: IconName }[] = [
  { label: 'Địa chỉ', value: '123 Đường Sức Khỏe, Phường An Bình, TP. Hồ Chí Minh', icon: 'location-outline' },
  { label: 'Hotline đặt lịch', value: '1900 1234', icon: 'call-outline' },
  { label: 'Email', value: 'lienhe@hospital-management.vn', icon: 'mail-outline' },
];

const faqs = [
  {
    question: 'Tôi có cần tạo tài khoản để đặt lịch khám không?',
    answer: 'Có. Bạn cần đăng ký tài khoản và tạo hồ sơ bệnh nhân để chúng tôi chuẩn bị trước thông tin khám.',
  },
  {
    question: 'Tôi có thể đặt lịch cho người thân không?',
    answer: 'Có. Một tài khoản có thể quản lý nhiều hồ sơ bệnh nhân, ví dụ cho cha mẹ hoặc con nhỏ.',
  },
  {
    question: 'Tôi nên đến trước giờ hẹn bao lâu?',
    answer: 'Bạn nên có mặt trước giờ hẹn khoảng 15 phút để làm thủ tục và đo các chỉ số cơ bản.',
  },
  {
    question: 'Trường hợp khẩn cấp tôi phải làm gì?',
    answer: 'Không đặt lịch trực tuyến. Hãy gọi ngay 115 hoặc đến trực tiếp Khoa Cấp cứu của bệnh viện.',
  },
];

export const HomeScreen: React.FC = () => {
  const navigation = useNavigation<RootNavigation>();
  const { isAuthenticated, user } = useAuth();
  const { width } = useWindowDimensions();

  // Measured width of the content column (excludes web scrollbars); estimate until first layout.
  const [contentWidth, setContentWidth] = useState(
    Math.min(width, MAX_WIDTH + PADDING * 2) - PADDING * 2,
  );
  const isWide = width >= 768;
  const columns = (wide: number, medium: number, narrow: number) =>
    width >= 1000 ? wide : width >= 600 ? medium : narrow;
  const itemWidth = (cols: number) => Math.floor((contentWidth - GAP * (cols - 1)) / cols);

  const specialtyWidth = itemWidth(columns(4, 2, 1));
  const stepWidth = itemWidth(columns(4, 2, 1));
  const statWidth = itemWidth(columns(4, 2, 2));
  const halfWidth = itemWidth(isWide ? 2 : 1);

  const goBooking = () => navigation.navigate(isAuthenticated ? 'Dashboard' : 'Login');

  // The doctor list needs a signed-in user. Cards only carry a name, so the department id is looked up by name.
  const openSpecialty = async (name: string) => {
    if (!isAuthenticated) {
      navigation.navigate('Login');
      return;
    }
    // Booking screens exist only for patients.
    if (!canAccess(user?.role, 'DoctorList')) {
      navigation.navigate('Dashboard');
      return;
    }
    try {
      const response = await bookingApi.departments();
      const department = response.data?.find(
        (d) => d.departmentName === name || d.departmentName.startsWith(name),
      );
      if (department) {
        navigation.navigate('DoctorList', {
          departmentId: department.departmentId,
          departmentName: department.departmentName,
        });
        return;
      }
    } catch {
      // Fall through to the department list.
    }
    navigation.navigate('DepartmentList');
  };

  return (
    <View style={styles.container}>
      <ScrollView contentContainerStyle={styles.scroll}>
        {/* Hero */}
        <View style={styles.hero}>
          <Image source={{ uri: HERO_IMAGE }} style={styles.heroImage} resizeMode="cover" />
          <LinearGradient
            colors={['rgba(2, 62, 138, 0.92)', 'rgba(0, 119, 182, 0.75)', 'rgba(0, 180, 216, 0.35)']}
            start={{ x: 0, y: 0 }}
            end={{ x: 1, y: 1 }}
            style={styles.heroOverlay}
          />
          <View style={[styles.content, styles.heroContent]}>
            <Text style={styles.heroBadge}>Hospital Management</Text>
            <Text style={[styles.heroTitle, !isWide && styles.heroTitleSmall]}>
              Chăm sóc sức khỏe tận tâm cho mọi gia đình
            </Text>
            <Text style={styles.heroText}>
              Đặt lịch khám với bác sĩ chuyên khoa chỉ trong vài phút, nhận phiếu khám ngay trên
              điện thoại hoặc máy tính và theo dõi hồ sơ sức khỏe của bạn mọi lúc.
            </Text>
            <View style={styles.heroActions}>
              <Button title="Đặt lịch khám" size="lg" variant="secondary" onPress={goBooking} />
              {isAuthenticated ? (
                <Button
                  title="Vào trang tổng quan"
                  size="lg"
                  variant="outline"
                  style={styles.heroOutline}
                  textStyle={styles.heroOutlineText}
                  onPress={() => navigation.navigate('Dashboard')}
                />
              ) : (
                <Button
                  title="Đăng nhập"
                  size="lg"
                  variant="outline"
                  style={styles.heroOutline}
                  textStyle={styles.heroOutlineText}
                  onPress={() => navigation.navigate('Login')}
                />
              )}
            </View>
            <View style={styles.heroHotline}>
              <Ionicons name="call" size={18} color={colors.white} />
              <Text style={styles.heroHotlineText}>Hotline đặt lịch: 1900 1234</Text>
            </View>
          </View>
        </View>

        <View
          style={[styles.content, styles.body]}
          onLayout={(e) => setContentWidth(e.nativeEvent.layout.width - PADDING * 2)}
        >
          {/* Quick stats */}
          <View style={[styles.grid, styles.statsGrid]}>
            {stats.map((s) => (
              <View key={s.label} style={[styles.statCard, { width: statWidth }]}>
                <Text style={styles.statValue}>{s.value}</Text>
                <Text style={styles.statLabel}>{s.label}</Text>
              </View>
            ))}
          </View>

          {/* Emergency notice */}
          <View style={styles.emergency}>
            <Ionicons name="alert-circle" size={28} color={colors.white} />
            <View style={styles.flex}>
              <Text style={styles.emergencyTitle}>Cấp cứu: gọi 115</Text>
              <Text style={styles.emergencyText}>
                Khi có dấu hiệu nguy hiểm như đau ngực, khó thở, co giật hoặc chấn thương nặng, hãy
                gọi 115 hoặc đến ngay Khoa Cấp cứu (mở cửa 24/7). Không chờ đặt lịch trực tuyến.
              </Text>
            </View>
          </View>

          {/* Specialties */}
          <Text style={styles.sectionTitle}>Chuyên khoa nổi bật</Text>
          <Text style={styles.sectionText}>
            Các chuyên khoa được nhiều người bệnh lựa chọn tại Hospital Management.
          </Text>
          <View style={styles.grid}>
            {specialties.map((s) => (
              <TouchableOpacity
                key={s.name}
                style={[styles.card, { width: specialtyWidth }]}
                activeOpacity={0.75}
                accessibilityRole="button"
                accessibilityLabel={`Xem bác sĩ khoa ${s.name}`}
                onPress={() => openSpecialty(s.name)}
              >
                <Image source={{ uri: s.image }} style={styles.cardImage} resizeMode="cover" />
                <View style={styles.cardBody}>
                  <Text style={styles.cardTitle}>{s.name}</Text>
                  <Text style={styles.cardText}>{s.description}</Text>
                </View>
              </TouchableOpacity>
            ))}
          </View>

          {/* Booking steps */}
          <Text style={styles.sectionTitle}>Đặt lịch khám chỉ với 4 bước</Text>
          <View style={styles.grid}>
            {steps.map((s, i) => (
              <View key={s.title} style={[styles.stepCard, { width: stepWidth }]}>
                <View style={styles.stepHeader}>
                  <View style={styles.stepNumber}>
                    <Text style={styles.stepNumberText}>{i + 1}</Text>
                  </View>
                  <Ionicons name={s.icon} size={26} color={colors.primary} />
                </View>
                <Text style={styles.cardTitle}>{s.title}</Text>
                <Text style={styles.cardText}>{s.description}</Text>
              </View>
            ))}
          </View>
          <View style={styles.centerAction}>
            <Button title="Đặt lịch khám ngay" onPress={goBooking} />
          </View>

          {/* Why choose us */}
          <Text style={styles.sectionTitle}>Vì sao chọn Hospital Management?</Text>
          <View style={styles.grid}>
            <Image
              source={{ uri: ABOUT_IMAGE }}
              style={[styles.aboutImage, { width: halfWidth }]}
              resizeMode="cover"
            />
            <View style={{ width: halfWidth, gap: GAP }}>
              {reasons.map((r) => (
                <View key={r.title} style={styles.reason}>
                  <View style={styles.iconCircle}>
                    <Ionicons name={r.icon} size={22} color={colors.primary} />
                  </View>
                  <View style={styles.flex}>
                    <Text style={styles.cardTitle}>{r.title}</Text>
                    <Text style={styles.cardText}>{r.description}</Text>
                  </View>
                </View>
              ))}
            </View>
          </View>

          {/* Working hours + contact */}
          <View style={[styles.grid, styles.sectionSpacing]}>
            <View style={[styles.infoCard, { width: halfWidth }]}>
              <Text style={styles.infoTitle}>Giờ làm việc</Text>
              {workingHours.map((h) => (
                <View key={h.day} style={styles.hoursRow}>
                  <Text style={styles.hoursDay}>{h.day}</Text>
                  <Text style={styles.hoursTime}>{h.time}</Text>
                </View>
              ))}
            </View>
            <View style={[styles.infoCard, { width: halfWidth }]}>
              <Text style={styles.infoTitle}>Liên hệ</Text>
              {contacts.map((c) => (
                <View key={c.label} style={styles.contactRow}>
                  <Ionicons name={c.icon} size={20} color={colors.primary} />
                  <View style={styles.flex}>
                    <Text style={styles.contactLabel}>{c.label}</Text>
                    <Text style={styles.contactValue}>{c.value}</Text>
                  </View>
                </View>
              ))}
            </View>
          </View>

          {/* FAQ */}
          <Text style={styles.sectionTitle}>Câu hỏi thường gặp</Text>
          <View style={styles.faqList}>
            {faqs.map((f) => (
              <View key={f.question} style={styles.faqItem}>
                <Text style={styles.faqQuestion}>{f.question}</Text>
                <Text style={styles.cardText}>{f.answer}</Text>
              </View>
            ))}
          </View>
        </View>

        {/* Footer */}
        <View style={styles.footer}>
          <View style={styles.content}>
            <Text style={styles.footerBrand}>Hospital Management</Text>
            <Text style={styles.footerText}>
              123 Đường Sức Khỏe, Phường An Bình, TP. Hồ Chí Minh · Hotline: 1900 1234 · Cấp cứu: 115
            </Text>
            <Text style={styles.footerNote}>
              Thông tin trên trang chỉ mang tính tham khảo, không thay thế chẩn đoán của bác sĩ.
            </Text>
            <Text style={styles.footerNote}>© {new Date().getFullYear()} Hospital Management.</Text>
          </View>
        </View>
      </ScrollView>
    </View>
  );
};

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: colors.background },
  scroll: { flexGrow: 1 },
  content: { width: '100%', maxWidth: MAX_WIDTH + PADDING * 2, alignSelf: 'center', paddingHorizontal: PADDING },
  flex: { flex: 1 },

  hero: { minHeight: 440, justifyContent: 'center', overflow: 'hidden' },
  heroImage: { position: 'absolute', top: 0, left: 0, right: 0, bottom: 0, width: '100%', height: '100%' },
  heroOverlay: { position: 'absolute', top: 0, left: 0, right: 0, bottom: 0 },
  heroContent: { paddingVertical: spacing.xxl },
  heroBadge: {
    ...typography.bodySmall,
    color: colors.white,
    fontWeight: '600',
    alignSelf: 'flex-start',
    backgroundColor: 'rgba(255, 255, 255, 0.2)',
    paddingHorizontal: spacing.md,
    paddingVertical: spacing.xs,
    borderRadius: borderRadius.full,
    marginBottom: spacing.md,
  },
  heroTitle: { fontSize: 40, lineHeight: 50, fontWeight: '700', color: colors.white, maxWidth: 640 },
  heroTitleSmall: { fontSize: 30, lineHeight: 38 },
  heroText: { ...typography.body, color: colors.white, opacity: 0.95, marginTop: spacing.md, maxWidth: 600 },
  heroActions: { flexDirection: 'row', flexWrap: 'wrap', gap: spacing.md, marginTop: spacing.lg },
  heroOutline: { borderColor: colors.white },
  heroOutlineText: { color: colors.white },
  heroHotline: { flexDirection: 'row', alignItems: 'center', gap: spacing.sm, marginTop: spacing.lg },
  heroHotlineText: { ...typography.body, color: colors.white, fontWeight: '600' },

  body: { paddingBottom: spacing.xxl },
  grid: { flexDirection: 'row', flexWrap: 'wrap', gap: GAP },
  sectionSpacing: { marginTop: spacing.xxl },
  sectionTitle: { ...typography.h2, color: colors.primaryDark, marginTop: spacing.xxl, marginBottom: spacing.sm },
  sectionText: { ...typography.body, color: colors.textSecondary, marginBottom: spacing.md },

  statsGrid: { marginTop: -spacing.xl },
  statCard: {
    backgroundColor: colors.surface,
    borderRadius: borderRadius.lg,
    padding: spacing.lg,
    alignItems: 'center',
    ...shadows.md,
  },
  statValue: { fontSize: 30, lineHeight: 38, fontWeight: '700', color: colors.primary },
  statLabel: { ...typography.bodySmall, color: colors.textSecondary, textAlign: 'center' },

  emergency: {
    flexDirection: 'row',
    gap: spacing.md,
    alignItems: 'flex-start',
    backgroundColor: colors.error,
    borderRadius: borderRadius.lg,
    padding: spacing.lg,
    marginTop: spacing.xl,
  },
  emergencyTitle: { ...typography.h3, color: colors.white },
  emergencyText: { ...typography.bodySmall, color: colors.white, marginTop: spacing.xs },

  card: { backgroundColor: colors.surface, borderRadius: borderRadius.lg, overflow: 'hidden', ...shadows.sm },
  cardImage: { width: '100%', aspectRatio: 4 / 3 },
  cardBody: { padding: spacing.md },
  cardTitle: { ...typography.body, fontWeight: '600', color: colors.text, marginBottom: spacing.xs },
  cardText: { ...typography.bodySmall, color: colors.textSecondary },

  stepCard: {
    backgroundColor: colors.surface,
    borderRadius: borderRadius.lg,
    padding: spacing.lg,
    borderTopWidth: 4,
    borderTopColor: colors.primary,
    ...shadows.sm,
  },
  stepHeader: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', marginBottom: spacing.md },
  stepNumber: {
    width: 36,
    height: 36,
    borderRadius: 18,
    backgroundColor: colors.primary,
    alignItems: 'center',
    justifyContent: 'center',
  },
  stepNumberText: { ...typography.body, fontWeight: '700', color: colors.white },
  centerAction: { alignItems: 'center', marginTop: spacing.lg },

  aboutImage: { aspectRatio: 4 / 3, borderRadius: borderRadius.lg },
  reason: { flexDirection: 'row', gap: spacing.md, alignItems: 'flex-start' },
  iconCircle: {
    width: 44,
    height: 44,
    borderRadius: 22,
    backgroundColor: colors.surfaceAlt,
    alignItems: 'center',
    justifyContent: 'center',
  },

  infoCard: {
    backgroundColor: colors.surface,
    borderRadius: borderRadius.lg,
    padding: spacing.lg,
    borderWidth: 1,
    borderColor: colors.border,
  },
  infoTitle: { ...typography.h3, color: colors.primaryDark, marginBottom: spacing.md },
  hoursRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    gap: spacing.md,
    paddingVertical: spacing.sm,
    borderBottomWidth: 1,
    borderBottomColor: colors.borderLight,
  },
  hoursDay: { ...typography.body, color: colors.text },
  hoursTime: { ...typography.body, color: colors.primary, fontWeight: '600', textAlign: 'right' },
  contactRow: { flexDirection: 'row', gap: spacing.md, alignItems: 'flex-start', marginBottom: spacing.md },
  contactLabel: { ...typography.caption, color: colors.textSecondary },
  contactValue: { ...typography.body, color: colors.text },

  faqList: { gap: spacing.sm },
  faqItem: {
    backgroundColor: colors.surface,
    borderRadius: borderRadius.md,
    padding: spacing.md,
    borderLeftWidth: 4,
    borderLeftColor: colors.secondary,
  },
  faqQuestion: { ...typography.body, fontWeight: '600', color: colors.text, marginBottom: spacing.xs },

  footer: { backgroundColor: colors.primaryDark, paddingVertical: spacing.xl },
  footerBrand: { ...typography.h3, color: colors.white, marginBottom: spacing.sm },
  footerText: { ...typography.bodySmall, color: colors.white },
  footerNote: { ...typography.caption, color: colors.primaryLight, marginTop: spacing.sm },
});
