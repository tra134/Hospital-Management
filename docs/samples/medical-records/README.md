# Sample medical record PDFs

**DỮ LIỆU MẪU — KHÔNG PHẢI HỒ SƠ Y TẾ THẬT.** Everything in these PDFs is fictional: the hospital,
people, addresses, phone numbers, ID numbers (CCCD `000000xxxxxx`, BHYT `DEMO-0000000xxxxx`) and
signatures. Use them only for demos and for testing upload or document viewing.

`generate_records.py` writes outpatient records (phiếu khám ngoại trú) and inpatient records
(bệnh án nội trú, with department transfer and a discharge paper). Fields follow the backend
entities `MedicalExaminationRecord`, `MedicalTest`, `Prescription`, `HospitalAdmission`,
`HospitalizationDetail` and `Discharge`. Departments, services and the first five medicines match
`tests/db/mock-data*.sql`. ICD-10 codes are real codes; check the names against the `icd10_code`
table (see `tests/db/icd10/README.md`).

## Requirements

- Python 3 with ReportLab (system package `python3-reportlab`; no venv needed on this machine).
- Noto Sans or DejaVu Sans TTF in `/usr/share/fonts/truetype/` for Vietnamese text.

Nothing is added to the app.

## Run

```bash
cd docs/samples/medical-records
python3 -I generate_records.py                    # 10 PDFs, seed 20261213, into ./pdf
python3 -I generate_records.py --count 20 --seed 7 --inpatient-ratio 0.5 --out /tmp/records
```

The same seed gives byte-identical PDFs.

## Check

```bash
pdftoppm -r 70 -png pdf/02-noi-tru-I500.pdf /tmp/preview
```
