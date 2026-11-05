package com.Hospital.api.security;

import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.staff.entity.Admin;
import com.Hospital.api.modules.staff.entity.Cashier;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.staff.entity.LaboratoryTechnician;
import com.Hospital.api.modules.staff.entity.Nurse;
import com.Hospital.api.modules.staff.entity.Pharmacist;
import com.Hospital.api.modules.staff.entity.Staff;
import com.Hospital.api.modules.staff.entity.SupportAgent;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.jspecify.annotations.Nullable;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@ToString(onlyExplicitlyIncluded = true)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)

public class CustomUserDetails implements UserDetails {

    @ToString.Include
    @EqualsAndHashCode.Include
    private Account account;

    private String secretHashPassword;

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities(){
        String role= resolveRole(account.getStaff());
        return List.of((GrantedAuthority) ()-> "ROLE_"+role);
    }

    private String resolveRole(Staff staff){
        if(staff==null) return "USER";
        if(staff instanceof Admin) return "ADMIN";
        if (staff instanceof Cashier) return "CASHIER";
        if (staff instanceof Pharmacist) return "PHARMACIST";
        if (staff instanceof LaboratoryTechnician) return "LABORATORY_TECHNICIAN";
        if (staff instanceof SupportAgent) return "SUPPORT_AGENT";

        if(staff instanceof Doctor doctor){
            return doctor.isHeadOfDepartment() ? "HEAD_DOCTOR" : "DOCTOR";
        }

        if(staff instanceof Nurse nurse){
            return nurse.isHeadOfDepartment() ? "HEAD_NURSE" : "NURSE";
        }

        return "USER";
    }

    @Override
    public @Nullable String getPassword() {
        return secretHashPassword;
    }

    @Override
    public String getUsername() {
        return account.getUserId().toString();
    }

    @Override
    public boolean isAccountNonExpired() {
        return UserDetails.super.isAccountNonExpired();
    }

    @Override
    public boolean isAccountNonLocked() {
        return UserDetails.super.isAccountNonLocked();
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return UserDetails.super.isCredentialsNonExpired();
    }

    @Override
    public boolean isEnabled() {
        return UserDetails.super.isEnabled();
    }
}
