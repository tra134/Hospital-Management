import React, { useState } from 'react';
import { Text, TouchableOpacity } from 'react-native';
import { Input } from '../../../components/common/Input';
import { inpatientApi } from '../../../services/staffApi';
import { formatMoney, unwrap } from '../../../utils/staff';
import type { Medicine } from '../../../types/staff';
import { staffStyles as s } from '../styles';

/** Search box that lists matching medicines and reports the one the user taps. */
export const MedicinePicker: React.FC<{ selected: Medicine | null; onSelect: (medicine: Medicine | null) => void }> = ({
  selected,
  onSelect,
}) => {
  const [query, setQuery] = useState('');
  const [options, setOptions] = useState<Medicine[]>([]);

  const search = async (text: string) => {
    setQuery(text);
    onSelect(null);
    try {
      setOptions(text.trim() ? await unwrap(inpatientApi.searchMedicines(text.trim(), 8)) : []);
    } catch {
      setOptions([]);
    }
  };

  return (
    <>
      <Input label="Tên thuốc" leftIcon="search-outline" value={selected ? selected.medicineName : query} onChangeText={search} />
      {!selected
        ? options.map((option) => (
            <TouchableOpacity
              key={option.medicineId}
              style={s.listRow}
              onPress={() => {
                onSelect(option);
                setOptions([]);
              }}
            >
              <Text style={s.text}>{option.medicineName}</Text>
              <Text style={s.secondary}>{formatMoney(option.price)}</Text>
            </TouchableOpacity>
          ))
        : null}
    </>
  );
};
