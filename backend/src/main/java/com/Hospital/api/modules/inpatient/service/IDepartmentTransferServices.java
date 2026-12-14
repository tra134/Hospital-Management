package com.Hospital.api.modules.inpatient.service;

import com.Hospital.api.common.dto.PaginationResponse;
import com.Hospital.api.modules.inpatient.constant.DepartmentTransferState;
import com.Hospital.api.modules.inpatient.dto.request.AcceptDepartmentTransferRequest;
import com.Hospital.api.modules.inpatient.dto.request.CreateDepartmentTransferRequest;
import com.Hospital.api.modules.inpatient.dto.request.RejectDepartmentTransferRequest;
import com.Hospital.api.modules.inpatient.dto.response.DepartmentTransferResponse;

import java.util.List;
import java.util.UUID;

public interface IDepartmentTransferServices {

    /** The treating doctor, or the head doctor of the patient's department, asks to move the patient. */
    DepartmentTransferResponse requestTransfer(String authorization, CreateDepartmentTransferRequest request);

    /** The head doctor or head nurse of the receiving department accepts and gives the patient a room. */
    DepartmentTransferResponse acceptTransfer(String authorization, UUID departmentTransferId,
                                              AcceptDepartmentTransferRequest request);

    DepartmentTransferResponse rejectTransfer(String authorization, UUID departmentTransferId,
                                              RejectDepartmentTransferRequest request);

    /** Transfers asked of the caller's department. Pages are 1-based; {@code state} may be null for all. */
    PaginationResponse<DepartmentTransferResponse> getIncomingTransfers(String authorization,
                                                                        DepartmentTransferState state,
                                                                        int page, int limit);

    /** Transfers the caller's department asked for. */
    PaginationResponse<DepartmentTransferResponse> getOutgoingTransfers(String authorization,
                                                                        DepartmentTransferState state,
                                                                        int page, int limit);

    /** Every transfer of one admission, oldest first. */
    List<DepartmentTransferResponse> getTransferHistory(String authorization, UUID hospitalAdmissionId);
}
