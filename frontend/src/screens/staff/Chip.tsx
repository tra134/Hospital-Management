import React from 'react';
import { Text, TouchableOpacity } from 'react-native';
import { staffStyles as s } from './styles';

/** A toggle used for tabs and multi-select options on the staff screens. */
export const Chip: React.FC<{ label: string; active: boolean; onPress: () => void }> = ({
  label,
  active,
  onPress,
}) => (
  <TouchableOpacity
    style={[s.chip, active && s.chipActive]}
    onPress={onPress}
    accessibilityRole="button"
    accessibilityState={{ selected: active }}
  >
    <Text style={[s.chipText, active && s.chipTextActive]}>{label}</Text>
  </TouchableOpacity>
);
