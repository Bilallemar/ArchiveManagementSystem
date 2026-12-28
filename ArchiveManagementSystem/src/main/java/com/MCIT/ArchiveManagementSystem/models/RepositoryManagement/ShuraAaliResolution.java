package com.MCIT.ArchiveManagementSystem.models.RepositoryManagement;

import java.time.LocalDate;

import com.MCIT.ArchiveManagementSystem.models.Auditable;
import com.MCIT.ArchiveManagementSystem.models.Management;
import com.MCIT.ArchiveManagementSystem.models.Org;
import com.MCIT.ArchiveManagementSystem.models.CabinetAddress.CabinetFile;
import com.MCIT.ArchiveManagementSystem.models.enums.ShuraAliDirection;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Entity
@Table(name = "shura_aali_resolutions")
@Data
@EqualsAndHashCode(callSuper = false)

public class ShuraAaliResolution extends Auditable {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Integer id;

  @Column(name = "send_date")
  private LocalDate sendDate;

  private String subject;

    @ManyToOne
  @JoinColumn(name = "org")
  private Org org;

  private String title;
  private String resolutionType;

  @Enumerated(EnumType.STRING)
  private ShuraAliDirection direction;

  @Column(name = "letter_number")
  private String letterNumber;

  @Column(name = "resolution_number")
  private String resolutionNo;

  @Column(name = "approval_year")
  private Integer approvalYear;

  @Column(length = 2000)
  private String remarks;
  @ManyToOne
  @JoinColumn(name = "management_id")
  private Management management;

  @ManyToOne
  @JoinColumn(name = "cabinet_file_id")
  private CabinetFile cabinetFile;

}
