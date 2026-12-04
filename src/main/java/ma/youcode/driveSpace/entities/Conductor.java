package ma.youcode.driveSpace.entities;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "conductors")
@DiscriminatorValue("CONDUCTOR")
@PrimaryKeyJoinColumn(name = "id")
@Getter
@Setter
@NoArgsConstructor
public class Conductor extends Users {

  @Column(name = "license_number", nullable = false, unique = true, length = 50)
  private String licenseNumber;

  @OneToMany(mappedBy = "conductor", fetch = FetchType.LAZY, orphanRemoval = true)
  private List<Vehicle> vehicles = new ArrayList<>();

}
