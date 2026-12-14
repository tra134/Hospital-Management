#!/usr/bin/env python3
"""Generate sample medical record PDFs with fictional data.

Every name, ID number, address and the hospital itself are made up. Each page carries the
banner "DỮ LIỆU MẪU — KHÔNG PHẢI HỒ SƠ Y TẾ THẬT" and a diagonal watermark.

Fields follow the backend entities: MedicalExaminationRecord, MedicalTest, Prescription /
PrescriptionItem, HospitalAdmission, HospitalizationDetail, TreatmentMedicine and Discharge.
Departments, examination services and medicines come from tests/db/mock-data*.sql.

Usage:
    python3 generate_records.py [--count 10] [--seed 20261213] [--out pdf]
"""

import argparse
import random
import uuid
from datetime import date, timedelta
from pathlib import Path

from reportlab import rl_config
from reportlab.lib import colors
from reportlab.lib.enums import TA_CENTER
from reportlab.lib.pagesizes import A4
from reportlab.lib.styles import ParagraphStyle
from reportlab.lib.units import mm
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont
from reportlab.platypus import (KeepTogether, PageBreak, Paragraph, SimpleDocTemplate, Spacer,
                                Table, TableStyle)

rl_config.invariant = 1  # same seed -> byte-identical PDFs (no timestamps or random IDs)

# --------------------------------------------------------------------------- fonts

FONT_DIRS = [Path("/usr/share/fonts/truetype/noto"), Path("/usr/share/fonts/truetype/dejavu")]
FONT_SETS = [
    ("NotoSans-Regular.ttf", "NotoSans-Bold.ttf", "NotoSans-Italic.ttf"),
    ("DejaVuSans.ttf", "DejaVuSans-Bold.ttf", "DejaVuSans-Oblique.ttf"),
]


def register_fonts():
    for d in FONT_DIRS:
        for regular, bold, italic in FONT_SETS:
            paths = [d / regular, d / bold, d / italic]
            if all(p.exists() for p in paths):
                for name, p in zip(("VN", "VN-Bold", "VN-Italic"), paths):
                    pdfmetrics.registerFont(TTFont(name, str(p)))
                pdfmetrics.registerFontFamily("VN", normal="VN", bold="VN-Bold",
                                              italic="VN-Italic", boldItalic="VN-Bold")
                return
    raise SystemExit("No Vietnamese-capable TTF font found (Noto Sans or DejaVu Sans).")


# --------------------------------------------------------------------------- fictional constants

HOSPITAL = "BỆNH VIỆN ĐA KHOA HOA SEN XANH (HƯ CẤU)"
HOSPITAL_ADDR = "Số 000 Đường Mẫu, Phường Thử Nghiệm, TP. Demo  ·  ĐT: 000 0000 0000"
SAMPLE_NOTE = "DỮ LIỆU MẪU — KHÔNG PHẢI HỒ SƠ Y TẾ THẬT"
CITY = "TP. Demo"

FAMILY = ["Nguyễn", "Trần", "Lê", "Phạm", "Hoàng", "Huỳnh", "Phan", "Vũ", "Võ", "Đặng", "Bùi",
          "Đỗ", "Hồ", "Ngô", "Dương", "Lý"]
MIDDLE_M = ["Văn", "Minh", "Đức", "Quốc", "Hữu", "Gia", "Thành", "Công"]
MIDDLE_F = ["Thị", "Ngọc", "Thu", "Thanh", "Mai", "Khánh", "Bảo", "Diệu"]
GIVEN_M = ["An", "Bình", "Cường", "Dũng", "Hải", "Hiếu", "Khoa", "Long", "Nam", "Phúc", "Quân",
           "Sơn", "Tâm", "Thắng", "Trí", "Vinh"]
GIVEN_F = ["Anh", "Châu", "Diễm", "Giang", "Hà", "Hương", "Lan", "Linh", "My", "Nhi", "Oanh",
           "Phương", "Quyên", "Thảo", "Trang", "Yến"]
JOBS = ["Nhân viên văn phòng", "Giáo viên", "Kỹ sư", "Buôn bán", "Nông dân", "Công nhân",
        "Hưu trí", "Sinh viên", "Nội trợ", "Tài xế"]
STREETS = ["Đường Mẫu Số 1", "Đường Thử Nghiệm", "Đường Hư Cấu", "Đường Ví Dụ", "Đường Demo"]
WARDS = ["Phường Mẫu A", "Phường Mẫu B", "Xã Thử Nghiệm", "Phường Giả Định"]
DEGREES = ["BS", "ThS", "TS", "PGS", "GS"]  # enum Degree

# Department ids and names as in tests/db/mock-data.sql
DEPT = {1: "Nội tổng quát", 2: "Nhi khoa", 3: "Tim mạch", 4: "Da liễu", 5: "Tai Mũi Họng",
        6: "Mắt", 7: "Sản phụ khoa", 8: "Răng Hàm Mặt"}
EXAM_SERVICE = {1: ("Khám Nội tổng quát", 150000), 2: ("Khám Nhi khoa", 180000),
                3: ("Khám Tim mạch", 350000), 4: ("Khám Da liễu", 250000),
                5: ("Khám Tai Mũi Họng", 220000), 6: ("Khám Mắt", 200000),
                7: ("Khám Sản phụ khoa", 300000), 8: ("Khám Răng Hàm Mặt", 250000)}

UNIT_VI = {"TUBE": "Tuýp", "BOTTLE": "Lọ", "BOX": "Hộp", "BAG": "Gói", "PIECE": "Viên",
           "CAPSULE": "Viên nang"}  # enum MedicineUnit

# name, unit, price (VND). The first five match tests/db/mock-data-accounts.sql.
MEDICINES = {
    "para": ("Paracetamol 500mg", "PIECE", 1000),
    "amox": ("Amoxicillin 500mg", "CAPSULE", 2500),
    "lora": ("Loratadin 10mg", "PIECE", 1500),
    "omep": ("Omeprazol 20mg", "CAPSULE", 3000),
    "vitc": ("Vitamin C 500mg", "PIECE", 800),
    "amlo": ("Amlodipin 5mg", "PIECE", 1200),
    "metf": ("Metformin 850mg", "PIECE", 900),
    "ator": ("Atorvastatin 20mg", "PIECE", 2800),
    "aspi": ("Aspirin 81mg", "PIECE", 700),
    "furo": ("Furosemid 40mg", "PIECE", 600),
    "bisa": ("Bisoprolol 2,5mg", "PIECE", 2200),
    "adap": ("Adapalen gel 0,1% 15g", "TUBE", 95000),
    "dexa": ("Natri clorid 0,9% nhỏ mắt 10ml", "BOTTLE", 4500),
    "tobr": ("Tobramycin 0,3% nhỏ mắt 5ml", "BOTTLE", 38000),
    "ores": ("Oresol 245 (gói)", "BAG", 3000),
    "augm": ("Amoxicillin + Acid clavulanic 625mg", "PIECE", 9500),
    "ibup": ("Ibuprofen 400mg", "PIECE", 1300),
    "chlo": ("Chlorhexidin 0,12% súc miệng 250ml", "BOTTLE", 52000),
    "metr": ("Metronidazol 250mg", "PIECE", 600),
    "zinc": ("Kẽm gluconat 10mg (gói)", "BAG", 4000),
}

# Lab tests: name, unit, reference low, high, decimals, price
LABS = {
    "wbc": ("Tổng phân tích tế bào máu — Bạch cầu (WBC)", "G/L", 4.0, 10.0, 1, 90000),
    "crp": ("Định lượng CRP", "mg/L", 0.0, 5.0, 1, 120000),
    "glu": ("Định lượng Glucose máu lúc đói", "mmol/L", 3.9, 6.4, 1, 40000),
    "hba1c": ("Định lượng HbA1c", "%", 4.0, 6.0, 1, 150000),
    "chol": ("Định lượng Cholesterol toàn phần", "mmol/L", 3.9, 5.2, 1, 50000),
    "ldl": ("Định lượng LDL-C", "mmol/L", 0.0, 3.4, 1, 60000),
    "crea": ("Định lượng Creatinin", "µmol/L", 62, 120, 0, 40000),
    "trop": ("Định lượng Troponin T hs", "ng/L", 0, 14, 0, 250000),
    "ntpro": ("Định lượng NT-proBNP", "pg/mL", 0, 125, 0, 450000),
    "hp": ("Test hơi thở C13 tìm H. pylori", "DOB", 0.0, 4.0, 1, 500000),
}
IMAGING = {
    "xq": ("Chụp X-quang ngực thẳng", 120000),
    "ecg": ("Điện tâm đồ (ECG)", 60000),
    "echo": ("Siêu âm tim", 350000),
    "ntmh": ("Nội soi Tai Mũi Họng", 200000),
    "xqr": ("Chụp X-quang răng cận chóp", 80000),
    "sa": ("Siêu âm phụ khoa", 180000),
    "slit": ("Soi đáy mắt / sinh hiển vi", 100000),
}

# ICD-10 codes and names follow the Vietnamese list (QĐ 4469/QĐ-BYT) used by the icd10 module.
OUTPATIENT = [
    dict(dept=1, icd=("J06.9", "Nhiễm trùng hô hấp trên cấp, không đặc hiệu"), age=(18, 65),
         reason="Sốt, đau họng, sổ mũi 3 ngày",
         symptom="Sốt 38,2°C, đau rát họng, chảy mũi trong, ho khan, mệt mỏi. Họng đỏ, không giả mạc.",
         labs=[("wbc", "hi"), ("crp", "hi")], imaging=[],
         meds=[("para", 1, (1, 0, 1, 1), 3, "Uống khi sốt trên 38,5°C, cách nhau ít nhất 4-6 giờ"),
               ("vitc", 1, (1, 0, 0, 0), 7, "Uống sau ăn sáng")],
         plan="Điều trị triệu chứng, nghỉ ngơi, uống nhiều nước, súc họng nước muối. "
              "Quay lại ngay nếu sốt cao liên tục trên 3 ngày hoặc khó thở.", recheck=None),
    dict(dept=1, icd=("K21.9", "Bệnh trào ngược dạ dày - thực quản không có viêm thực quản"),
         age=(25, 60), reason="Ợ nóng, nóng rát sau xương ức 2 tuần",
         symptom="Ợ chua, nóng rát vùng thượng vị và sau xương ức, tăng khi nằm sau ăn. Bụng mềm.",
         labs=[("hp", "lo")], imaging=[],
         meds=[("omep", 1, (1, 0, 0, 0), 28, "Uống trước ăn sáng 30 phút")],
         plan="Dùng thuốc ức chế bơm proton 4 tuần. Ăn chậm, tránh ăn khuya, hạn chế cà phê, "
              "rượu bia, đồ chua cay. Kê cao đầu giường.", recheck=28),
    dict(dept=3, icd=("I10", "Bệnh tăng huyết áp vô căn (nguyên phát)"), age=(45, 75),
         reason="Đau đầu, đo huyết áp tại nhà cao",
         symptom="Đau đầu vùng chẩm buổi sáng, huyết áp đo tại nhà 150-160/90-95 mmHg. "
                 "Không đau ngực, không khó thở.",
         labs=[("chol", "hi"), ("ldl", "hi"), ("crea", "ok")], imaging=["ecg"],
         meds=[("amlo", 1, (1, 0, 0, 0), 30, "Uống buổi sáng, cùng giờ mỗi ngày"),
               ("ator", 1, (0, 0, 0, 1), 30, "Uống buổi tối")],
         plan="Điều trị hạ áp và rối loạn lipid máu. Giảm muối dưới 5 g/ngày, tập thể dục "
              "30 phút/ngày, tự theo dõi huyết áp và ghi sổ.", recheck=30),
    dict(dept=2, icd=("J20.9", "Viêm phế quản cấp, không đặc hiệu"), age=(3, 12),
         reason="Ho có đờm, sốt nhẹ 4 ngày",
         symptom="Ho có đờm trắng đục, sốt 37,8-38°C, phổi nghe ran ngáy hai bên, không co kéo.",
         labs=[("wbc", "hi"), ("crp", "hi")], imaging=["xq"],
         meds=[("amox", 1, (1, 0, 1, 0), 7, "Uống sau ăn"),
               ("para", 1, (0, 0, 0, 0), 3, "Uống khi sốt trên 38,5°C (liều theo cân nặng)")],
         plan="Kháng sinh 7 ngày, vệ sinh mũi họng, cho trẻ uống đủ nước. "
              "Đưa trẻ đến viện ngay nếu thở nhanh, co kéo lồng ngực, bỏ bú.", recheck=7),
    dict(dept=4, icd=("L70.0", "Trứng cá thông thường"), age=(16, 28),
         reason="Mụn trứng cá vùng mặt 6 tháng",
         symptom="Nhiều nhân mụn đóng, mụn sẩn viêm vùng trán và hai má, vài mụn mủ, không nang.",
         labs=[], imaging=[],
         meds=[("adap", 1, (0, 0, 0, 1), 60, "Thoa lớp mỏng vùng mụn buổi tối, tránh vùng mắt")],
         plan="Rửa mặt sữa rửa mặt dịu nhẹ 2 lần/ngày, dùng kem chống nắng, không nặn mụn.",
         recheck=42),
    dict(dept=5, icd=("J01.9", "Viêm xoang cấp, không đặc hiệu"), age=(20, 55),
         reason="Nghẹt mũi, chảy mũi đặc, đau vùng má 7 ngày",
         symptom="Chảy mũi vàng đặc, nghẹt mũi hai bên, đau nhức vùng má, giảm ngửi. "
                 "Nội soi: dịch mủ khe giữa hai bên.",
         labs=[], imaging=["ntmh"],
         meds=[("augm", 1, (1, 0, 1, 0), 10, "Uống đầu bữa ăn"),
               ("lora", 1, (0, 0, 0, 1), 10, "Uống buổi tối")],
         plan="Kháng sinh 10 ngày, rửa mũi nước muối sinh lý 2-3 lần/ngày.", recheck=10),
    dict(dept=6, icd=("H10.3", "Viêm kết mạc cấp, không đặc hiệu"), age=(10, 60),
         reason="Đỏ mắt, chảy ghèn 2 ngày",
         symptom="Mắt phải đỏ, cộm, chảy ghèn vàng, thị lực không giảm, giác mạc trong.",
         labs=[], imaging=["slit"],
         meds=[("tobr", 1, (1, 1, 1, 1), 7, "Nhỏ mắt phải 1 giọt mỗi lần"),
               ("dexa", 1, (1, 1, 1, 1), 7, "Rửa mắt trước khi nhỏ thuốc")],
         plan="Vệ sinh mắt, không dụi mắt, dùng khăn riêng, rửa tay thường xuyên.", recheck=7),
    dict(dept=1, icd=("E11.9", "Bệnh đái tháo đường không phụ thuộc insulin, không có biến chứng"),
         age=(40, 70), reason="Khát nhiều, tiểu nhiều, sụt 3 kg trong 2 tháng",
         symptom="Khát nước, tiểu nhiều lần, mệt mỏi. Không tê bì chân, không nhìn mờ.",
         labs=[("glu", "hi"), ("hba1c", "hi"), ("crea", "ok")], imaging=[],
         meds=[("metf", 1, (1, 0, 0, 1), 30, "Uống ngay sau ăn sáng và ăn tối")],
         plan="Khởi trị Metformin, chế độ ăn giảm đường bột, tập luyện đều đặn. "
              "Tự theo dõi đường huyết, khám mắt định kỳ.", recheck=30),
    dict(dept=8, icd=("K02.1", "Sâu ngà răng"), age=(12, 50),
         reason="Ê buốt răng hàm dưới khi ăn đồ lạnh",
         symptom="Răng 36 có lỗ sâu mặt nhai, ê buốt khi kích thích lạnh, hết khi bỏ kích thích.",
         labs=[], imaging=["xqr"],
         meds=[("ibup", 1, (0, 0, 0, 0), 3, "Uống sau ăn khi đau"),
               ("chlo", 1, (1, 0, 0, 1), 7, "Súc miệng 15 ml trong 30 giây, không nuốt")],
         plan="Đã nạo ngà sâu và trám composite răng 36. Chải răng 2 lần/ngày, dùng chỉ nha khoa.",
         recheck=180),
    dict(dept=7, icd=("N76.0", "Viêm âm đạo cấp"), age=(22, 45), female=True,
         reason="Khí hư bất thường, ngứa 5 ngày",
         symptom="Khí hư màu xám, mùi hôi, ngứa rát nhẹ. Không sốt, không đau bụng.",
         labs=[], imaging=["sa"],
         meds=[("metr", 2, (1, 0, 1, 0), 7, "Uống sau ăn, kiêng rượu bia khi dùng thuốc")],
         plan="Điều trị kháng sinh 7 ngày, vệ sinh đúng cách, tái khám nếu triệu chứng không giảm.",
         recheck=14),
]

INPATIENT = [
    dict(start=1, end=3, icd=("I20.0", "Cơn đau thắt ngực không ổn định"), age=(55, 78),
         reason="Đau ngực trái khi nghỉ, kéo dài 15 phút",
         symptom="Đau thắt ngực trái lan vai trái, vã mồ hôi, đỡ khi nghỉ. Huyết áp 150/90 mmHg.",
         underlying="Tăng huyết áp 5 năm", transfer_reason="ECG ST chênh xuống V4-V6, Troponin tăng "
         "nhẹ, cần theo dõi và điều trị chuyên khoa tim mạch",
         labs=[("trop", "hi"), ("chol", "hi"), ("ldl", "hi")], imaging=["ecg", "echo"],
         progress=["Còn đau ngực âm ỉ, ECG ST chênh xuống V4-V6.",
                   "Hết đau ngực, sinh hiệu ổn định, chuyển khoa Tim mạch.",
                   "Không tái phát đau ngực, Troponin giảm.",
                   "Tỉnh, ăn uống được, đi lại nhẹ nhàng không đau ngực.",
                   "Ổn định, đủ điều kiện ra viện."],
         ward_meds=[("aspi", 1, (1, 0, 0, 0)), ("ator", 2, (0, 0, 0, 1)), ("bisa", 1, (1, 0, 0, 0))],
         discharge_meds=[("aspi", 1, (1, 0, 0, 0), 30, "Uống sau ăn sáng"),
                         ("ator", 2, (0, 0, 0, 1), 30, "Uống buổi tối"),
                         ("bisa", 1, (1, 0, 0, 0), 30, "Uống buổi sáng")],
         treatments="Kháng kết tập tiểu cầu, statin liều cao, chẹn beta, theo dõi monitor.",
         summary="Bệnh nhân vào viện vì đau thắt ngực khi nghỉ. Điều trị nội khoa đáp ứng tốt, "
                 "hết đau ngực, men tim về giới hạn bình thường.",
         note="Tái khám Tim mạch, cân nhắc chụp mạch vành theo hẹn. Ngừng gắng sức nặng."),
    dict(start=2, end=None, icd=("J18.9", "Viêm phổi, không đặc hiệu"), age=(2, 10),
         reason="Sốt cao, ho, thở nhanh 3 ngày",
         symptom="Sốt 39°C, ho đờm, thở nhanh 40 lần/phút, phổi ran nổ đáy phải, SpO2 94%.",
         underlying="Không", transfer_reason=None,
         labs=[("wbc", "hi"), ("crp", "hi")], imaging=["xq"],
         progress=["Sốt 38,8°C, thở nhanh, thở oxy kính mũi 1 lít/phút.",
                   "Sốt giảm, còn ho, SpO2 97% khí trời.",
                   "Hết sốt, ăn uống khá, phổi giảm ran.",
                   "Hết sốt 48 giờ, đủ điều kiện ra viện."],
         ward_meds=[("augm", 1, (1, 0, 1, 0)), ("para", 1, (0, 0, 0, 0))],
         discharge_meds=[("augm", 1, (1, 0, 1, 0), 5, "Uống sau ăn, hoàn tất đủ liệu trình")],
         treatments="Kháng sinh đường tĩnh mạch chuyển đường uống, hạ sốt, thở oxy hỗ trợ.",
         summary="Trẻ nhập viện vì viêm phổi thùy dưới phải. Đáp ứng tốt với kháng sinh, "
                 "hết sốt, X-quang kiểm tra cải thiện.",
         note="Uống đủ kháng sinh. Đưa trẻ đến ngay nếu sốt lại hoặc thở nhanh."),
    dict(start=1, end=5, icd=("J36", "Áp xe quanh amidan"), age=(18, 45),
         reason="Đau họng dữ dội, khó nuốt, há miệng hạn chế",
         symptom="Sốt 38,9°C, đau họng bên trái, nuốt đau, há miệng hạn chế, "
                 "trụ trước amidan trái phồng đỏ.",
         underlying="Viêm amidan tái phát", transfer_reason="Nghi áp xe quanh amidan, cần nội soi "
         "và chích tháo mủ tại chuyên khoa Tai Mũi Họng",
         labs=[("wbc", "hi"), ("crp", "hi")], imaging=["ntmh"],
         progress=["Sốt cao, đau họng nhiều, há miệng hạn chế.",
                   "Chuyển khoa Tai Mũi Họng, chích tháo mủ ổ áp xe.",
                   "Giảm đau, hết sốt, nuốt được thức ăn lỏng.",
                   "Ăn uống bình thường, vết chích khô."],
         ward_meds=[("augm", 1, (1, 0, 1, 0)), ("metr", 2, (1, 0, 1, 0)), ("para", 1, (1, 0, 1, 0))],
         discharge_meds=[("augm", 1, (1, 0, 1, 0), 5, "Uống đầu bữa ăn"),
                         ("chlo", 1, (1, 0, 0, 1), 7, "Súc họng sau ăn")],
         treatments="Kháng sinh phối hợp, chích tháo mủ áp xe, giảm đau hạ sốt, súc họng.",
         summary="Bệnh nhân vào viện vì áp xe quanh amidan trái. Đã chích tháo mủ, điều trị "
                 "kháng sinh, hết sốt, ăn uống bình thường.",
         note="Hẹn tái khám Tai Mũi Họng để cân nhắc cắt amidan khi ổn định."),
    dict(start=1, end=3, icd=("I50.0", "Suy tim sung huyết"), age=(60, 85),
         reason="Khó thở khi nằm, phù hai chân 1 tuần",
         symptom="Khó thở phải ngồi dậy về đêm, phù mềm hai chân, ran ẩm hai đáy phổi, "
                 "tĩnh mạch cổ nổi.",
         underlying="Tăng huyết áp, bệnh mạch vành", transfer_reason="NT-proBNP tăng cao, siêu âm "
         "tim EF giảm, chuyển chuyên khoa Tim mạch điều trị suy tim",
         labs=[("ntpro", "hi"), ("crea", "hi")], imaging=["xq", "ecg", "echo"],
         progress=["Khó thở nhiều, phù chân 2+, thở oxy 2 lít/phút.",
                   "Chuyển khoa Tim mạch, lợi tiểu tĩnh mạch, tiểu 2,5 lít/24 giờ.",
                   "Giảm khó thở, nằm đầu thấp được, giảm phù.",
                   "Hết phù, cân nặng giảm 3 kg so với lúc vào.",
                   "Ổn định, chuyển lợi tiểu đường uống.",
                   "Đủ điều kiện ra viện."],
         ward_meds=[("furo", 1, (1, 1, 0, 0)), ("bisa", 1, (1, 0, 0, 0)), ("aspi", 1, (1, 0, 0, 0))],
         discharge_meds=[("furo", 1, (1, 0, 0, 0), 30, "Uống buổi sáng"),
                         ("bisa", 1, (1, 0, 0, 0), 30, "Uống buổi sáng"),
                         ("aspi", 1, (1, 0, 0, 0), 30, "Uống sau ăn sáng")],
         treatments="Lợi tiểu, chẹn beta, hạn chế muối và nước, thở oxy hỗ trợ.",
         summary="Bệnh nhân vào viện vì đợt mất bù suy tim. Đáp ứng tốt với điều trị lợi tiểu, "
                 "hết phù, giảm khó thở.",
         note="Cân nặng mỗi sáng, tăng trên 2 kg trong 3 ngày phải tái khám ngay. Ăn nhạt."),
]


# --------------------------------------------------------------------------- random helpers

class Gen:
    def __init__(self, seed):
        self.r = random.Random(seed)

    def uid(self):
        return uuid.UUID(int=self.r.getrandbits(128), version=4)

    def person(self, age_range, female=None, today=date(2026, 12, 13)):
        r = self.r
        if female is None:
            female = r.random() < 0.5
        name = " ".join([r.choice(FAMILY), r.choice(MIDDLE_F if female else MIDDLE_M),
                         r.choice(GIVEN_F if female else GIVEN_M)])
        age = r.randint(*age_range)
        dob = today - timedelta(days=age * 365 + r.randint(0, 364))
        return dict(
            name=name, female=female, dob=dob, age=age,
            job="Học sinh" if age < 16 else r.choice(JOBS),
            cccd="000000" + "".join(str(r.randint(0, 9)) for _ in range(6)),
            bhyt="DEMO-" + "0000000" + "".join(str(r.randint(0, 9)) for _ in range(5)),
            phone="0000 " + "".join(str(r.randint(0, 9)) for _ in range(6)),
            address=f"Số {r.randint(1, 199)} {r.choice(STREETS)}, {r.choice(WARDS)}, {CITY}",
            relative=f"{r.choice(FAMILY)} {r.choice(MIDDLE_M + MIDDLE_F)} "
                     f"{r.choice(GIVEN_M + GIVEN_F)}",
            allergy=r.choice(["Chưa ghi nhận", "Chưa ghi nhận", "Dị ứng hải sản",
                              "Chưa ghi nhận", "Dị ứng Penicillin (nổi mẩn)"]),
        )

    def doctor(self):
        r = self.r
        female = r.random() < 0.5
        deg = r.choices(DEGREES, weights=[4, 3, 2, 1, 0.5])[0]
        name = " ".join([r.choice(FAMILY), r.choice(MIDDLE_F if female else MIDDLE_M),
                         r.choice(GIVEN_F if female else GIVEN_M)])
        return f"{deg}. {name}"

    def nurse(self):
        r = self.r
        return "ĐD. " + " ".join([r.choice(FAMILY), r.choice(MIDDLE_F), r.choice(GIVEN_F)])

    def lab_value(self, key, kind):
        _, _, lo, hi, dec, _ = LABS[key]
        span = hi - lo
        if kind == "hi":
            v = hi + span * self.r.uniform(0.15, 1.2)
        elif kind == "lo":
            v = lo + span * self.r.uniform(0.05, 0.4)
        else:
            v = lo + span * self.r.uniform(0.2, 0.8)
        return round(v, dec) if dec else int(round(v))

    def vitals(self, fever=False):
        r = self.r
        t = round(r.uniform(38.0, 39.2) if fever else r.uniform(36.5, 37.2), 1)
        return dict(temp=f"{t}".replace(".", ","),
                    bp=f"{r.randint(105, 150)}/{r.randint(65, 92)}",
                    hr=str(r.randint(68, 108)), weight=r.randint(14, 80))


def fmt_date(d):
    return d.strftime("%d/%m/%Y")


def money(v):
    return f"{int(round(v)):,}".replace(",", ".") + " đ"


def num(v):
    return f"{v}".replace(".", ",")


# --------------------------------------------------------------------------- styles and layout

ACCENT = colors.HexColor("#0B5D7A")
LIGHT = colors.HexColor("#E8F1F5")
WARN = colors.HexColor("#B3261E")


def styles():
    base = dict(fontName="VN", fontSize=9.5, leading=13)
    return dict(
        body=ParagraphStyle("body", **base),
        small=ParagraphStyle("small", **{**base, "fontSize": 8.5, "leading": 11}),
        cell=ParagraphStyle("cell", **{**base, "fontSize": 8.5, "leading": 11}),
        cellb=ParagraphStyle("cellb", **{**base, "fontName": "VN-Bold", "fontSize": 8.5,
                                         "leading": 11, "textColor": colors.white}),
        title=ParagraphStyle("title", fontName="VN-Bold", fontSize=15, leading=20,
                             alignment=TA_CENTER, textColor=ACCENT, spaceAfter=2),
        sub=ParagraphStyle("sub", fontName="VN-Italic", fontSize=9, leading=12,
                           alignment=TA_CENTER, spaceAfter=6),
        h=ParagraphStyle("h", fontName="VN-Bold", fontSize=10.5, leading=14, textColor=ACCENT,
                         spaceBefore=8, spaceAfter=3, keepWithNext=1),
        center=ParagraphStyle("center", **{**base, "alignment": TA_CENTER}),
    )


S = None  # set in main after fonts are registered

PAGE_W, PAGE_H = A4
MARGIN = 15 * mm
CONTENT_W = PAGE_W - 2 * MARGIN


def make_page_decor(form_code, record_code):
    def draw(canvas, doc):
        canvas.saveState()
        # diagonal watermark
        canvas.setFillColor(colors.Color(0.85, 0.15, 0.1, alpha=0.09))
        canvas.setFont("VN-Bold", 46)
        canvas.translate(PAGE_W / 2, PAGE_H / 2)
        canvas.rotate(35)
        canvas.drawCentredString(0, 20, "DỮ LIỆU MẪU")
        canvas.setFont("VN-Bold", 22)
        canvas.drawCentredString(0, -20, "KHÔNG PHẢI HỒ SƠ Y TẾ THẬT")
        canvas.restoreState()

        canvas.saveState()
        # top warning banner
        canvas.setFillColor(WARN)
        canvas.rect(0, PAGE_H - 8 * mm, PAGE_W, 8 * mm, stroke=0, fill=1)
        canvas.setFillColor(colors.white)
        canvas.setFont("VN-Bold", 10)
        canvas.drawCentredString(PAGE_W / 2, PAGE_H - 5.5 * mm, SAMPLE_NOTE)
        # hospital header
        top = PAGE_H - 13 * mm
        canvas.setFillColor(ACCENT)
        canvas.circle(MARGIN + 5 * mm, top - 3.5 * mm, 5 * mm, stroke=0, fill=1)
        canvas.setFillColor(colors.white)
        canvas.setFont("VN-Bold", 9)
        canvas.drawCentredString(MARGIN + 5 * mm, top - 4.6 * mm, "HSX")
        canvas.setFillColor(colors.black)
        canvas.setFont("VN", 7.5)
        canvas.drawString(MARGIN + 12 * mm, top, "SỞ Y TẾ TP. DEMO (HƯ CẤU)")
        canvas.setFont("VN-Bold", 10)
        canvas.setFillColor(ACCENT)
        canvas.drawString(MARGIN + 12 * mm, top - 4.5 * mm, HOSPITAL)
        canvas.setFont("VN", 7.5)
        canvas.setFillColor(colors.black)
        canvas.drawString(MARGIN + 12 * mm, top - 8.5 * mm, HOSPITAL_ADDR)
        canvas.setFont("VN", 8)
        canvas.drawRightString(PAGE_W - MARGIN, top, f"Mẫu số: {form_code}")
        canvas.setFont("VN-Bold", 8)
        canvas.drawRightString(PAGE_W - MARGIN, top - 4.5 * mm, f"Mã: {record_code}")
        canvas.setStrokeColor(ACCENT)
        canvas.setLineWidth(1.2)
        canvas.line(MARGIN, top - 11 * mm, PAGE_W - MARGIN, top - 11 * mm)
        # footer
        canvas.setStrokeColor(colors.grey)
        canvas.setLineWidth(0.4)
        canvas.line(MARGIN, 12 * mm, PAGE_W - MARGIN, 12 * mm)
        canvas.setFont("VN-Italic", 7.5)
        canvas.setFillColor(WARN)
        canvas.drawString(MARGIN, 8 * mm, SAMPLE_NOTE + " · Tên, số giấy tờ, địa chỉ đều hư cấu.")
        canvas.setFillColor(colors.black)
        canvas.drawRightString(PAGE_W - MARGIN, 8 * mm, f"Trang {doc.page}")
        canvas.restoreState()
    return draw


def P(text, style="body"):
    return Paragraph(text, S[style])


def kv_table(rows, cols=2):
    """rows: list of (label, value). Laid out in `cols` label/value pairs per line."""
    data, line = [], []
    for label, value in rows:
        line += [P(f"<b>{label}</b>", "cell"), P(str(value), "cell")]
        if len(line) == cols * 2:
            data.append(line)
            line = []
    if line:
        data.append(line + [""] * (cols * 2 - len(line)))
    label_w = 30 * mm
    value_w = CONTENT_W / cols - label_w
    t = Table(data, colWidths=[label_w, value_w] * cols)
    t.setStyle(TableStyle([
        ("VALIGN", (0, 0), (-1, -1), "TOP"),
        ("GRID", (0, 0), (-1, -1), 0.3, colors.HexColor("#B8CCD6")),
        *[("BACKGROUND", (c, 0), (c, -1), LIGHT) for c in range(0, cols * 2, 2)],
        ("TOPPADDING", (0, 0), (-1, -1), 2.5), ("BOTTOMPADDING", (0, 0), (-1, -1), 2.5),
    ]))
    return t


def grid_table(header, rows, widths):
    data = [[P(h, "cellb") for h in header]]
    data += [[c if not isinstance(c, str) else P(c, "cell") for c in r] for r in rows]
    t = Table(data, colWidths=widths, repeatRows=1)
    t.setStyle(TableStyle([
        ("BACKGROUND", (0, 0), (-1, 0), ACCENT),
        ("ROWBACKGROUNDS", (0, 1), (-1, -1), [colors.white, LIGHT]),
        ("GRID", (0, 0), (-1, -1), 0.3, colors.HexColor("#B8CCD6")),
        ("VALIGN", (0, 0), (-1, -1), "MIDDLE"),
        ("TOPPADDING", (0, 0), (-1, -1), 2.5), ("BOTTOMPADDING", (0, 0), (-1, -1), 2.5),
    ]))
    return t


def signatures(sign_date, blocks):
    """blocks: list of (role, name or None)."""
    date_line = (f"<i>{CITY}, ngày {sign_date.day:02d} tháng {sign_date.month:02d} "
                 f"năm {sign_date.year}</i>")
    cells = []
    for role, name in blocks:
        signed = "<font color='#0B5D7A'><i>(Đã ký — chữ ký mẫu)</i></font>" if name else \
                 "<i>(Ký, ghi rõ họ tên)</i>"
        cells.append(P(f"<b>{role}</b><br/>{signed}<br/><br/><br/><b>{name or ''}</b>", "center"))
    w = CONTENT_W / len(blocks)
    t = Table([[""] * (len(blocks) - 1) + [P(date_line, "center")], cells],
              colWidths=[w] * len(blocks))
    t.setStyle(TableStyle([("VALIGN", (0, 0), (-1, -1), "TOP"),
                           ("TOPPADDING", (0, 1), (-1, 1), 6)]))
    return KeepTogether([Spacer(1, 8), t])


PENICILLINS = {"amox", "augm"}


def fix_allergy(p, med_keys):
    if PENICILLINS & set(med_keys) and "Penicillin" in p["allergy"]:
        p["allergy"] = "Chưa ghi nhận"


def admin_section(p):
    return [
        P("I. HÀNH CHÍNH", "h"),
        kv_table([
            ("Họ và tên", f"<b>{p['name'].upper()}</b>"),
            ("Giới tính", "Nữ" if p["female"] else "Nam"),
            ("Ngày sinh", f"{fmt_date(p['dob'])} ({p['age']} tuổi)"),
            ("Nghề nghiệp", p["job"]),
            ("Số CCCD (giả)", p["cccd"]),
            ("Số thẻ BHYT (giả)", p["bhyt"]),
            ("Dân tộc", "Kinh"),
            ("Điện thoại", p["phone"]),
            ("Địa chỉ", p["address"]),
            ("Người thân", f"{p['relative']} — ĐT: 0000 000000"),
        ]),
    ]


def tests_section(g, case, test_date, title):
    rows = []
    total = 0
    for key, kind in case["labs"]:
        name, unit, lo, hi, dec, price = LABS[key]
        v = g.lab_value(key, kind)
        flag = "<font color='#B3261E'><b>Cao</b></font>" if v > hi else \
               ("<font color='#B3261E'><b>Thấp</b></font>" if v < lo else "Bình thường")
        ref = f"{num(lo)} – {num(hi)}" if lo else f"&lt; {num(hi)}"
        rows.append([f"MT{str(g.uid())[:13]}", name, f"<b>{num(v)}</b> {unit}", ref, flag])
        total += price
    for key in case["imaging"]:
        name, price = IMAGING[key]
        rows.append([f"MT{str(g.uid())[:13]}", name, IMAGING_RESULT[key](case), "—", "Đã có KQ"])
        total += price
    if not rows:
        return [P(title, "h"), P("Không chỉ định cận lâm sàng.", "body")], 0
    return [P(title, "h"),
            P(f"Ngày thực hiện: {fmt_date(test_date)} · Trạng thái: Hoàn thành (DONE)", "small"),
            Spacer(1, 2),
            grid_table(["Mã chỉ định", "Dịch vụ", "Kết quả", "Tham chiếu", "Đánh giá"], rows,
                       [34 * mm, 52 * mm, 44 * mm, 24 * mm, CONTENT_W - 154 * mm])], total


IMAGING_RESULT = {
    "xq": lambda c: "Đám mờ đáy phổi phải" if c["icd"][0] == "J18.9" else
                    ("Bóng tim to, sung huyết phổi" if c["icd"][0] == "I50.0"
                     else "Tăng đậm rốn phổi hai bên"),
    "ecg": lambda c: "ST chênh xuống V4-V6" if c["icd"][0] == "I20.0" else
                     ("Nhịp xoang, dày thất trái" if c["icd"][0] in ("I10", "I50.0")
                      else "Nhịp xoang đều"),
    "echo": lambda c: "EF 35%, giãn thất trái" if c["icd"][0] == "I50.0" else
                      "EF 55%, giảm động nhẹ thành trước",
    "ntmh": lambda c: "Ổ áp xe trụ trước amidan trái" if c["icd"][0] == "J36" else
                      "Dịch mủ khe giữa hai bên, niêm mạc phù nề",
    "xqr": lambda c: "Tổn thương sâu ngà răng 36, chưa tới tủy",
    "sa": lambda c: "Tử cung, hai phần phụ bình thường",
    "slit": lambda c: "Kết mạc cương tụ, giác mạc trong, đáy mắt bình thường",
}


def prescription_section(g, meds, title, code=None):
    code = code or str(g.uid())[:13].upper().replace("-", "")  # Prescription.generatePrescriptionCode
    rows, total = [], 0
    for i, (key, per_time, (m, n, a, e), days, howto) in enumerate(meds, 1):
        name, unit, price = MEDICINES[key]
        times = m + n + a + e
        if unit in ("TUBE", "BOTTLE"):
            qty = 1 if days <= 30 else 2
        else:
            qty = per_time * (times or 2) * days
        total += qty * price
        sched = " · ".join(lbl for lbl, on in zip(("Sáng", "Trưa", "Chiều", "Tối"), (m, n, a, e))
                           if on) or "Khi cần"
        dose = f"{per_time} {UNIT_VI[unit].lower()}/lần" if unit not in ("TUBE", "BOTTLE") \
            else "Theo hướng dẫn"
        rows.append([str(i), f"<b>{name}</b>", UNIT_VI[unit], str(qty), dose, sched,
                     f"{days} ngày", howto])
    return [P(title, "h"),
            P(f"Mã đơn thuốc: <b>{code}</b> · Tổng tiền thuốc (tham khảo): {money(total)}", "small"),
            Spacer(1, 2),
            grid_table(["STT", "Tên thuốc", "ĐVT", "SL", "Liều", "Thời điểm", "Số ngày",
                        "Cách dùng"], rows,
                       [10 * mm, 40 * mm, 16 * mm, 10 * mm, 20 * mm, 26 * mm, 16 * mm,
                        CONTENT_W - 138 * mm])], total


# --------------------------------------------------------------------------- documents

def build_outpatient(g, case, path, idx):
    p = g.person(case["age"], female=True if case.get("female") else None)
    fix_allergy(p, [m[0] for m in case["meds"]])
    visit = date(2026, 1, 5) + timedelta(days=g.r.randint(0, 330))
    record_id = g.uid()
    record_code = "KB" + str(record_id)[:13].upper()
    dept = case["dept"]
    service, fee = EXAM_SERVICE[dept]
    doctor = g.doctor()
    fever = case["icd"][0] in ("J06.9", "J20.9")
    v = g.vitals(fever)

    story = [Spacer(1, 4), P("PHIẾU KHÁM BỆNH NGOẠI TRÚ", "title"),
             P(f"Hồ sơ khám (MedicalExaminationRecord): {record_id}", "sub")]
    story += admin_section(p)
    story += [P("II. THÔNG TIN KHÁM BỆNH", "h"), kv_table([
        ("Ngày khám", fmt_date(visit)),
        ("Mã lịch hẹn", "BK" + str(g.uid())[:8].upper()),
        ("Khoa", DEPT[dept]),
        ("Phòng khám", f"P.{dept}0{g.r.randint(1, 3)} — {DEPT[dept]}"),
        ("Dịch vụ", f"{service} ({money(fee)})"),
        ("Bác sĩ khám", doctor),
        ("Trạng thái", "Đã khám xong (DONE)"),
        ("Tiền sử dị ứng", p["allergy"]),
    ])]
    story += [P("III. LÝ DO KHÁM VÀ TRIỆU CHỨNG", "h"),
              P(f"<b>Lý do khám:</b> {case['reason']}."),
              P(f"<b>Triệu chứng (symptom):</b> {case['symptom']}"),
              P(f"<b>Sinh hiệu:</b> Nhiệt độ {v['temp']}°C · Huyết áp {v['bp']} mmHg · "
                f"Mạch {v['hr']} lần/phút · Cân nặng {v['weight'] if p['age'] < 16 else v['weight'] + 30} kg")]
    tests, _ = tests_section(g, case, visit, "IV. CHỈ ĐỊNH CẬN LÂM SÀNG VÀ KẾT QUẢ")
    story += tests
    story += [P("V. CHẨN ĐOÁN", "h"),
              kv_table([("Chẩn đoán", f"<b>{case['icd'][1]}</b>"),
                        ("Mã ICD-10", f"<b>{case['icd'][0]}</b>")])]
    presc, _ = prescription_section(g, case["meds"], "VI. ĐƠN THUỐC")
    story += presc
    recheck = visit + timedelta(days=case["recheck"]) if case["recheck"] else None
    # keep the closing section with the signatures so a signature never stands alone on a page
    story.append(KeepTogether([
        P("VII. HƯỚNG ĐIỀU TRỊ VÀ LỜI DẶN", "h"), P(case["plan"]),
        P(f"<b>Ngày tái khám:</b> {fmt_date(recheck) if recheck else 'Không hẹn — tái khám khi có dấu hiệu bất thường'}"),
        signatures(visit, [("NGƯỜI BỆNH / NGƯỜI NHÀ", None), ("BÁC SĨ KHÁM BỆNH", doctor)])]))

    doc = SimpleDocTemplate(str(path), pagesize=A4, leftMargin=MARGIN, rightMargin=MARGIN,
                            topMargin=34 * mm, bottomMargin=16 * mm,
                            title=f"Phiếu khám mẫu {record_code} — {SAMPLE_NOTE}",
                            author=f"{HOSPITAL} — dữ liệu mẫu", subject=SAMPLE_NOTE)
    decor = make_page_decor("01/NGT-DEMO", record_code)
    doc.build(story, onFirstPage=decor, onLaterPages=decor)
    return dict(kind="Ngoại trú", code=record_code, name=p["name"], dept=DEPT[dept],
                icd=case["icd"][0])


def build_inpatient(g, case, path, idx):
    p = g.person(case["age"])
    fix_allergy(p, [m[0] for m in case["ward_meds"] + case["discharge_meds"]])
    admit = date(2026, 1, 10) + timedelta(days=g.r.randint(0, 300))
    adm_id = g.uid()
    adm_code = "HA" + str(adm_id)[:13].upper()  # HospitalAdmission.generateAdmissionCode
    days = len(case["progress"])
    discharge_day = admit + timedelta(days=days)
    start, end = case["start"], case["end"]
    final_dept = end or start
    doc_admit, doc_final = g.doctor(), g.doctor()
    if not end:
        doc_final = doc_admit
    nurse = g.nurse()
    head = g.doctor()
    room = f"P.{final_dept}{g.r.randint(10, 19)} — Giường {g.r.randint(1, 8):02d}"
    room_fee_per_day = g.r.choice([250000, 300000, 350000])
    fever = case["icd"][0] in ("J18.9", "J36")

    story = [Spacer(1, 4), P("BỆNH ÁN NỘI TRÚ", "title"),
             P(f"Mã nhập viện (hospitalAdmissionCode): {adm_code} · Trạng thái: Đã ra viện "
               f"(DISCHARGED)", "sub")]
    story += admin_section(p)
    story += [P("II. THÔNG TIN NHẬP VIỆN", "h"), kv_table([
        ("Ngày nhập viện", fmt_date(admit)),
        ("Hồ sơ khám gốc", str(g.uid())),
        ("Khoa vào viện", DEPT[start]),
        ("Khoa ra viện", DEPT[final_dept]),
        ("Phòng / giường", room),
        ("BS chỉ định nhập viện", doc_admit),
        ("Điều dưỡng phụ trách", nurse),
        ("Tiền sử dị ứng", p["allergy"]),
        ("Bệnh nền", case["underlying"]),
        ("Lý do vào viện", case["reason"]),
    ])]
    story += [P("III. TRIỆU CHỨNG VÀ CHẨN ĐOÁN", "h"),
              P(f"<b>Triệu chứng khi vào viện:</b> {case['symptom']}"),
              kv_table([("Chẩn đoán", f"<b>{case['icd'][1]}</b>"),
                        ("Mã ICD-10", f"<b>{case['icd'][0]}</b>")])]

    story.append(P("IV. QUÁ TRÌNH CHUYỂN KHOA", "h"))
    if end:
        tdate = admit + timedelta(days=1)
        story.append(grid_table(
            ["Ngày", "Từ khoa", "Đến khoa", "Lý do chuyển", "Bác sĩ nhận"],
            [[fmt_date(admit), "Khoa Khám bệnh", DEPT[start], "Nhập viện điều trị", doc_admit],
             [fmt_date(tdate), DEPT[start], f"<b>{DEPT[end]}</b>", case["transfer_reason"],
              doc_final]],
            [22 * mm, 28 * mm, 28 * mm, CONTENT_W - 118 * mm, 40 * mm]))
    else:
        story.append(P(f"Không chuyển khoa. Điều trị tại khoa {DEPT[start]} trong suốt thời gian "
                       "nằm viện."))

    tests, test_total = tests_section(g, case, admit, "V. CẬN LÂM SÀNG")
    story += tests

    story.append(P("VI. DIỄN BIẾN ĐIỀU TRỊ (HospitalizationDetail)", "h"))
    rows, med_total = [], 0
    for i, text in enumerate(case["progress"]):
        d = admit + timedelta(days=i)
        v = g.vitals(fever and i < 2)
        dept_now = DEPT[end] if end and i >= 1 else DEPT[start]
        meds = ", ".join(f"{MEDICINES[k][0]} ×{q}" for k, q, _ in case["ward_meds"])
        for k, q, sch in case["ward_meds"]:
            med_total += MEDICINES[k][2] * q * max(sum(sch), 1)
        rows.append([fmt_date(d), dept_now, f"{v['temp']}°C<br/>{v['bp']}<br/>{v['hr']} l/p",
                     text, meds])
    story.append(grid_table(["Ngày", "Khoa", "T° / HA / Mạch", "Diễn biến bệnh", "Y lệnh thuốc"],
                            rows, [22 * mm, 24 * mm, 22 * mm, 56 * mm, CONTENT_W - 124 * mm]))

    room_fee = room_fee_per_day * days
    total = room_fee + test_total + med_total
    paid = total - g.r.choice([0, 0, 150000])
    story += [P("VII. CHI PHÍ ĐIỀU TRỊ (THAM KHẢO)", "h"), kv_table([
        ("Tiền phòng", f"{money(room_fee)} ({days} ngày)"),
        ("Cận lâm sàng", money(test_total)),
        ("Thuốc nội trú", money(med_total)),
        ("Tổng chi phí", f"<b>{money(total)}</b>"),
        ("Đã thanh toán", money(paid)),
        ("Phí ra viện", money(total - paid) + (" (đã thanh toán)" if total == paid else "")),
    ])]
    story.append(signatures(discharge_day, [("ĐIỀU DƯỠNG", nurse), ("BÁC SĨ ĐIỀU TRỊ", doc_final)]))

    # ---- discharge paper (Discharge entity)
    recheck = discharge_day + timedelta(days=g.r.choice([7, 14, 30]))
    story += [PageBreak(), Spacer(1, 4), P("GIẤY RA VIỆN", "title"),
              P(f"Kèm theo bệnh án nội trú {adm_code}", "sub"),
              kv_table([
                  ("Họ và tên", f"<b>{p['name'].upper()}</b>"),
                  ("Tuổi / giới", f"{p['age']} · {'Nữ' if p['female'] else 'Nam'}"),
                  ("Số CCCD (giả)", p["cccd"]),
                  ("Số thẻ BHYT (giả)", p["bhyt"]),
                  ("Địa chỉ", p["address"]),
                  ("Khoa", DEPT[final_dept]),
                  ("Vào viện", fmt_date(admit)),
                  ("Ra viện", fmt_date(discharge_day)),
              ]),
              P("Chẩn đoán ra viện", "h"),
              kv_table([("Chẩn đoán", f"<b>{case['icd'][1]}</b>"),
                        ("Mã ICD-10", f"<b>{case['icd'][0]}</b>")]),
              P("Tóm tắt quá trình điều trị (dischargeSummary)", "h"), P(case["summary"]),
              P("Phương pháp điều trị (treatments)", "h"), P(case["treatments"]),
              P("Tình trạng ra viện", "h"), P("Bệnh ổn định, ra viện."),
              P("Lời dặn (note)", "h"), P(case["note"]),
              P(f"<b>Ngày tái khám:</b> {fmt_date(recheck)} tại khoa {DEPT[final_dept]}.")]
    presc, _ = prescription_section(g, case["discharge_meds"], "Đơn thuốc ra viện")
    story += presc
    story.append(signatures(discharge_day, [("TRƯỞNG KHOA", head), ("BÁC SĨ ĐIỀU TRỊ", doc_final)]))

    doc = SimpleDocTemplate(str(path), pagesize=A4, leftMargin=MARGIN, rightMargin=MARGIN,
                            topMargin=34 * mm, bottomMargin=16 * mm,
                            title=f"Bệnh án nội trú mẫu {adm_code} — {SAMPLE_NOTE}",
                            author=f"{HOSPITAL} — dữ liệu mẫu", subject=SAMPLE_NOTE)
    decor = make_page_decor("02/NT-DEMO", adm_code)
    doc.build(story, onFirstPage=decor, onLaterPages=decor)
    return dict(kind="Nội trú", code=adm_code, name=p["name"],
                dept=DEPT[start] + (f" → {DEPT[end]}" if end else ""), icd=case["icd"][0])


def main():
    global S
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--count", type=int, default=10, help="number of PDFs (default 10)")
    ap.add_argument("--seed", type=int, default=20261213, help="random seed (default 20261213)")
    ap.add_argument("--inpatient-ratio", type=float, default=0.4,
                    help="share of inpatient records (default 0.4)")
    ap.add_argument("--out", type=Path, default=Path(__file__).resolve().parent / "pdf",
                    help="output folder (default ./pdf next to this script)")
    args = ap.parse_args()

    register_fonts()
    S = styles()
    g = Gen(args.seed)
    args.out.mkdir(parents=True, exist_ok=True)

    n_in = round(args.count * args.inpatient_ratio)
    kinds = ["in"] * n_in + ["out"] * (args.count - n_in)
    g.r.shuffle(kinds)
    out_cases = OUTPATIENT[:]
    in_cases = INPATIENT[:]
    g.r.shuffle(out_cases)
    g.r.shuffle(in_cases)
    oi = ii = 0
    for i, kind in enumerate(kinds, 1):
        if kind == "out":
            case = out_cases[oi % len(out_cases)]
            oi += 1
            path = args.out / f"{i:02d}-ngoai-tru-{case['icd'][0].replace('.', '')}.pdf"
            info = build_outpatient(g, case, path, i)
        else:
            case = in_cases[ii % len(in_cases)]
            ii += 1
            path = args.out / f"{i:02d}-noi-tru-{case['icd'][0].replace('.', '')}.pdf"
            info = build_inpatient(g, case, path, i)
        print(f"{path}  [{info['kind']}] {info['code']} · {info['name']} · {info['dept']} · "
              f"ICD {info['icd']}")


if __name__ == "__main__":
    main()
