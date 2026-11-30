# ICD-10 data (Phase E)

The `icd10_code` table holds the Vietnamese ICD-10 list. The data is not in this repository: its
licence does not allow redistribution. Download the source and generate the SQL locally. Both the
`.json` and the `.sql` files in this folder are in `.gitignore`.

## Source

- HL7 Vietnam VN Core 0.10.0, CodeSystem `http://fhir.hl7.org.vn/core/CodeSystem/vn-icd10-cs`,
  version 2026-07-01. Based on TT 06/2026/TT-BYT and QĐ 1849/QĐ-BYT, built on QĐ 4469/QĐ-BYT and
  QĐ 98/QĐ-BYT.
- URL: https://downloads.fhir.hl7.org.vn/core/0.10.0/terminology/clinical/CodeSystem-vn-icd10-cs.full.json
- sha256: `758282ed8c3dfe99e4956d44975f5f1cc16dca77673e89a57c984fa7afd51af0`
- Copyright: Cục Quản lý Khám, chữa bệnh — Bộ Y tế. The source states that redistribution and use
  need approval from the IG owner before production use.

The source has no chapter names. `generate_icd10_sql.py` lists the 22 names and the code range of
each chapter, and stops if a code falls outside its chapter range. Check the names against the
appendix of QĐ 4469/QĐ-BYT.

## Generate

```bash
cd tests/db/icd10
curl -fLo CodeSystem-vn-icd10-cs.full.json \
  https://downloads.fhir.hl7.org.vn/core/0.10.0/terminology/clinical/CodeSystem-vn-icd10-cs.full.json
sha256sum CodeSystem-vn-icd10-cs.full.json
python3 -I generate_icd10_sql.py CodeSystem-vn-icd10-cs.full.json icd10_code.sql
```

It prints `codes=15844`. Cancelled codes are skipped.

## Load

The SQL is idempotent and runs in one transaction. It creates `icd10_code` with an index on
`name_search`, adds the nullable column `icd_code` to `medical_examination_record` and
`hospital_admission`, and inserts the codes with `ON CONFLICT DO NOTHING`. Hibernate adds the
foreign keys when the backend starts.

Load it into a database whose schema already exists:

```bash
psql -v ON_ERROR_STOP=1 -h localhost -U postgres -d hospital_local -f icd10_code.sql
```

Run it against Supabase or any shared database only with the owner's approval.
