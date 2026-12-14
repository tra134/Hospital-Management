import React, { useState } from 'react';
import {
  View,
  Text,
  ScrollView,
  StyleSheet,
  Image,
  TouchableOpacity,
  Linking,
  useWindowDimensions,
} from 'react-native';
import { LinearGradient } from 'expo-linear-gradient';
import { Ionicons } from '@expo/vector-icons';
import { colors, spacing, typography, borderRadius, shadows } from '../../theme';
import { useNavigation } from '@react-navigation/native';
import type { RootNavigation } from '../../types';
import { useAuth } from '../../context/AuthContext';
import { staffTilesForRole, type StaffEntryScreen } from '../../navigation/staffRoles';

type IconName = keyof typeof Ionicons.glyphMap;
type TileRoute =
  | 'DepartmentList'
  | 'BookingList'
  | 'PatientProfiles'
  | 'MedicalRecords'
  | 'Account'
  | 'Assistant'
  | 'AdminStatistics'
  | 'AdminAccounts'
  | 'AdminStaffs'
  | 'AdminDepartments'
  | 'AdminRooms'
  | 'AdminServices'
  | 'AdminMedicines'
  | 'AdminSchedules'
  | StaffEntryScreen;

const MAX_WIDTH = 1100;
const PADDING = spacing.lg;
const GAP = spacing.md;

const BANNER_IMAGE = 'https://images.unsplash.com/photo-1631217868264-e5b90bb7e133?w=800&q=80';

const roleLabels: Record<string, string> = {
  User: 'Bệnh nhân',
  Doctor: 'Bác sĩ',
  HeadDoctor: 'Trưởng khoa (bác sĩ)',
  Nurse: 'Điều dưỡng',
  HeadNurse: 'Điều dưỡng trưởng',
  Admin: 'Quản trị viên',
  Cashier: 'Thu ngân',
  Pharmacist: 'Dược sĩ',
  LaboratoryTechnician: 'Kỹ thuật viên xét nghiệm',
  SupportAgent: 'Nhân viên hỗ trợ',
};

const nurseTypeLabels: Record<string, string> = {
  CLINICAL_NURSE: 'Điều dưỡng phòng khám',
  INPATIENT_NURSE: 'Điều dưỡng nội trú',
};

// Tiles shown only to patients (role "User").
const patientTiles: { title: string; description: string; icon: IconName; route: TileRoute }[] = [
  { title: 'Đặt lịch khám', description: 'Chọn chuyên khoa, bác sĩ và giờ khám', icon: 'calendar-outline', route: 'DepartmentList' },
  { title: 'Lịch hẹn của tôi', description: 'Xem và theo dõi các lịch đã đặt', icon: 'list-outline', route: 'BookingList' },
  { title: 'Hồ sơ bệnh nhân', description: 'Quản lý hồ sơ của bạn và người thân', icon: 'people-outline', route: 'PatientProfiles' },
  { title: 'Hồ sơ khám bệnh', description: 'Kết quả khám, chẩn đoán và đơn thuốc', icon: 'document-text-outline', route: 'MedicalRecords' },
  { title: 'Tài khoản', description: 'Thông tin cá nhân và mật khẩu', icon: 'person-circle-outline', route: 'Account' },
];

// Tiles shown to every role.
const commonTiles: { title: string; description: string; icon: IconName; route: TileRoute }[] = [
  { title: 'Hỏi trợ lý', description: 'Giải đáp nhanh các thắc mắc về sức khỏe', icon: 'chatbubbles-outline', route: 'Assistant' },
];

// Tiles shown only to admins.
const adminTiles: { title: string; description: string; icon: IconName; route: TileRoute }[] = [
  { title: 'Thống kê', description: 'Doanh thu, lượt đặt khám và theo từng khoa', icon: 'bar-chart-outline', route: 'AdminStatistics' },
  { title: 'Tài khoản', description: 'Tìm, khoá và khôi phục tài khoản', icon: 'people-outline', route: 'AdminAccounts' },
  { title: 'Nhân viên', description: 'Bác sĩ, điều dưỡng và các vai trò khác', icon: 'id-card-outline', route: 'AdminStaffs' },
  { title: 'Khoa', description: 'Khoa, trưởng khoa, bác sĩ và điều dưỡng', icon: 'business-outline', route: 'AdminDepartments' },
  { title: 'Phòng', description: 'Phòng khám, điều trị và xét nghiệm', icon: 'bed-outline', route: 'AdminRooms' },
  { title: 'Dịch vụ', description: 'Dịch vụ khám, xét nghiệm và giá', icon: 'pricetags-outline', route: 'AdminServices' },
  { title: 'Thuốc', description: 'Danh mục thuốc, giá và tồn kho', icon: 'medkit-outline', route: 'AdminMedicines' },
  { title: 'Lịch khám', description: 'Lịch bác sĩ theo phòng và ngày', icon: 'calendar-outline', route: 'AdminSchedules' },
];

const healthTips = [
  {
    title: 'Ăn uống cân bằng mỗi ngày',
    url: 'https://www.vinmec.com/vie/bai-viet/che-do-an-uong-can-bang-la-gi-va-lam-the-nao-de-dat-duoc-vi',
    summary: 'Ưu tiên rau xanh, trái cây, đạm nạc và hạn chế đồ chiên rán, nhiều đường.',
    image: 'https://images.unsplash.com/photo-1490645935967-10de6ba17061?w=800&q=80',
  },
  {
    title: 'Vận động 30 phút mỗi ngày',
    url: 'https://www.vinmec.com/vie/bai-viet/nen-tap-duc-bao-nhieu-phut-moi-ngay-vi',
    summary: 'Đi bộ nhanh, đạp xe hay tập thể dục nhẹ giúp tim mạch khỏe mạnh hơn.',
    image: 'https://images.unsplash.com/photo-1571019613454-1cb2f99b2d8b?w=800&q=80',
  },
  {
    title: 'Ngủ đủ giấc, giảm căng thẳng',
    url: 'https://www.vinmec.com/vie/bai-viet/ngu-bao-nhieu-tieng-mot-ngay-la-du-vi',
    summary: 'Người trưởng thành nên ngủ 7-8 tiếng mỗi đêm để cơ thể phục hồi.',
    image: 'https://images.unsplash.com/photo-1541781774459-bb2af2f05b55?w=800&q=80',
  },
  {
    title: 'Tiêm chủng đầy đủ, đúng lịch',
    url: 'https://www.vinmec.com/vie/bai-viet/lich-tiem-vac-xin-cho-nguoi-lon-tu-19-den-tren-65-tuoi-vi',
    summary: 'Tiêm phòng giúp bảo vệ bạn và cộng đồng trước nhiều bệnh truyền nhiễm.',
    image: 'https://images.unsplash.com/photo-1584515979956-d9f6e5d09982?w=800&q=80',
  },
];

export const DashboardScreen: React.FC = () => {
  const navigation = useNavigation<RootNavigation>();
  const { user } = useAuth();
  const { width } = useWindowDimensions();
  // Measured width of the content column (excludes web scrollbars); estimate until first layout.
  const [contentWidth, setContentWidth] = useState(
    Math.min(width, MAX_WIDTH + PADDING * 2) - PADDING * 2,
  );
  if (!user) return null;

  const isNurse = user.role === 'Nurse' || user.role === 'HeadNurse';
  const roleTiles =
    user.role === 'User'
      ? patientTiles
      : user.role === 'Admin'
        ? adminTiles
        : staffTilesForRole(user.role).map((t) => ({ ...t, icon: t.icon as IconName }));
  const tiles = [...roleTiles, ...commonTiles];

  const columns = width >= 1000 ? 3 : width >= 600 ? 2 : 1;
  const tipColumns = width >= 1000 ? 4 : width >= 600 ? 2 : 1;
  const itemWidth = (cols: number) => Math.floor((contentWidth - GAP * (cols - 1)) / cols);

  return (
    <View style={styles.container}>
      <ScrollView contentContainerStyle={styles.scroll}>
        <View
          style={styles.content}
          onLayout={(e) => setContentWidth(e.nativeEvent.layout.width - PADDING * 2)}
        >
          {/* Greeting banner */}
          <View style={styles.banner}>
            <Image source={{ uri: BANNER_IMAGE }} style={styles.bannerImage} resizeMode="cover" />
            <LinearGradient
              colors={['rgba(2, 62, 138, 0.92)', 'rgba(0, 119, 182, 0.7)', 'rgba(0, 180, 216, 0.25)']}
              start={{ x: 0, y: 0 }}
              end={{ x: 1, y: 0 }}
              style={styles.bannerOverlay}
            />
            <View style={styles.bannerContent}>
              <Text style={styles.bannerHello}>Xin chào,</Text>
              <Text style={styles.bannerName}>{user.fullName}</Text>
              <Text style={styles.bannerText}>Vai trò: {roleLabels[user.role] ?? user.role}</Text>
              {isNurse && user.nurseType ? (
                <Text style={styles.bannerText}>
                  Loại điều dưỡng: {nurseTypeLabels[user.nurseType] ?? user.nurseType}
                </Text>
              ) : null}
              <Text style={styles.bannerSub}>
                Chúc bạn một ngày khỏe mạnh cùng Hospital Management.
              </Text>
            </View>
          </View>

          {/* Feature tiles */}
          <Text style={styles.sectionTitle}>Tiện ích</Text>
          <View style={styles.grid}>
            {tiles.map((t) => (
              <TouchableOpacity
                key={t.route}
                style={[styles.tile, { width: itemWidth(columns) }]}
                activeOpacity={0.75}
                accessibilityRole="button"
                // Every tile route takes no params; the full union is too big for navigate's overloads.
                onPress={() => (navigation.navigate as (name: TileRoute) => void)(t.route)}
              >
                <View style={styles.tileIcon}>
                  <Ionicons name={t.icon} size={26} color={colors.primary} />
                </View>
                <View style={styles.flex}>
                  <Text style={styles.tileTitle}>{t.title}</Text>
                  <Text style={styles.tileText}>{t.description}</Text>
                </View>
                <Ionicons name="chevron-forward" size={20} color={colors.textLight} />
              </TouchableOpacity>
            ))}
          </View>
          {roleTiles.length === 0 ? (
            <Text style={styles.note}>
              Các tính năng dành cho vai trò này sẽ được bổ sung trong các bản cập nhật tiếp theo.
            </Text>
          ) : null}

          {/* Emergency notice */}
          <View style={styles.emergency}>
            <Ionicons name="alert-circle" size={28} color={colors.white} />
            <View style={styles.flex}>
              <Text style={styles.emergencyTitle}>Cấp cứu: gọi 115</Text>
              <Text style={styles.emergencyText}>
                Nếu bạn hoặc người thân đau ngực, khó thở, co giật hay bị chấn thương nặng, hãy gọi
                115 hoặc đến ngay Khoa Cấp cứu. Đặt lịch trực tuyến không dành cho trường hợp khẩn cấp.
              </Text>
            </View>
          </View>

          {/* Health tips */}
          <Text style={styles.sectionTitle}>Cẩm nang sức khỏe</Text>
          <View style={styles.grid}>
            {healthTips.map((tip) => (
              <TouchableOpacity
                key={tip.title}
                style={[styles.tipCard, { width: itemWidth(tipColumns) }]}
                activeOpacity={0.75}
                accessibilityRole="link"
                accessibilityLabel={tip.title}
                onPress={() => Linking.openURL(tip.url)}
              >
                <Image source={{ uri: tip.image }} style={styles.tipImage} resizeMode="cover" />
                <View style={styles.tipBody}>
                  <Text style={styles.tileTitle}>{tip.title}</Text>
                  <Text style={styles.tileText}>{tip.summary}</Text>
                  <Text style={styles.tipLink}>Đọc bài viết trên Vinmec</Text>
                </View>
              </TouchableOpacity>
            ))}
          </View>
        </View>
      </ScrollView>
    </View>
  );
};

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: colors.background },
  scroll: { paddingVertical: spacing.lg },
  content: { width: '100%', maxWidth: MAX_WIDTH + PADDING * 2, alignSelf: 'center', paddingHorizontal: PADDING },
  flex: { flex: 1 },
  grid: { flexDirection: 'row', flexWrap: 'wrap', gap: GAP },
  sectionTitle: { ...typography.h2, color: colors.primaryDark, marginTop: spacing.xl, marginBottom: spacing.md },

  banner: { minHeight: 220, borderRadius: borderRadius.xl, overflow: 'hidden', justifyContent: 'center' },
  bannerImage: { position: 'absolute', top: 0, left: 0, right: 0, bottom: 0, width: '100%', height: '100%' },
  bannerOverlay: { position: 'absolute', top: 0, left: 0, right: 0, bottom: 0 },
  bannerContent: { padding: spacing.xl },
  bannerHello: { ...typography.body, color: colors.white, opacity: 0.9 },
  bannerName: { ...typography.h1, color: colors.white, marginBottom: spacing.sm },
  bannerText: { ...typography.body, color: colors.white },
  bannerSub: { ...typography.bodySmall, color: colors.white, opacity: 0.9, marginTop: spacing.md },

  tile: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: spacing.md,
    backgroundColor: colors.surface,
    borderRadius: borderRadius.lg,
    padding: spacing.lg,
    borderWidth: 1,
    borderColor: colors.border,
    ...shadows.sm,
  },
  tileIcon: {
    width: 52,
    height: 52,
    borderRadius: 26,
    backgroundColor: colors.surfaceAlt,
    alignItems: 'center',
    justifyContent: 'center',
  },
  tileTitle: { ...typography.body, fontWeight: '600', color: colors.text, marginBottom: spacing.xs },
  tileText: { ...typography.bodySmall, color: colors.textSecondary },
  note: { ...typography.bodySmall, color: colors.textSecondary, marginTop: spacing.md },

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

  tipCard: { backgroundColor: colors.surface, borderRadius: borderRadius.lg, overflow: 'hidden', ...shadows.sm },
  tipImage: { width: '100%', aspectRatio: 16 / 10 },
  tipBody: { padding: spacing.md },
  tipLink: { ...typography.bodySmall, color: colors.primary, marginTop: spacing.sm },
});
