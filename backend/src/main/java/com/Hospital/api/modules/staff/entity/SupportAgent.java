package com.Hospital.api.modules.staff.entity;

import com.Hospital.api.modules.chat.entity.Conversation;
import com.Hospital.api.modules.staff.entity.Staff;
import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.util.ArrayList;
import java.util.List;

@Entity
@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@DiscriminatorValue("SupportAgent")
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class SupportAgent extends Staff {

    @OneToMany(mappedBy = "supportAgent")
    @JsonBackReference
    private List<Conversation> conversations = new ArrayList<>();
}