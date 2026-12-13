import { Alert, Platform } from 'react-native';

/** Asks before a destructive action; `window.confirm` on the web, an Alert elsewhere. */
export function confirmAction(title: string, message: string, onConfirm: () => void) {
  if (Platform.OS === 'web') {
    if (window.confirm(message)) onConfirm();
    return;
  }
  Alert.alert(title, message, [
    { text: 'Huỷ', style: 'cancel' },
    { text: 'Đồng ý', style: 'destructive', onPress: onConfirm },
  ]);
}
