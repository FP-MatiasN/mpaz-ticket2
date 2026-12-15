package cl.mpaz.tickets.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;

// ENTIDAD: cada objeto Ticket es una fila de la tabla "tickets" en Neon.
// el id es el numero de ticket: la secuencia parte en 1001 (MP-1001, MP-1002...)
@Entity
@Table(name = "tickets")
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "ticket_seq")
    @SequenceGenerator(name = "ticket_seq", sequenceName = "ticket_seq", initialValue = 1001, allocationSize = 1)
    private Long id;

    @Column(nullable = false)
    private String owner; // correo de quien reporto

    @Column(name = "owner_name", nullable = false)
    private String ownerName;

    @Column(nullable = false)
    private String category;

    @Column(nullable = false)
    private String location;

    @Column(nullable = false, length = 1000)
    private String description;

    @Column(nullable = false)
    private String priority;

    @Column(nullable = false)
    private String status;

    @Column(name = "comentario", length = 500)
    private String comment;

    @Column(name = "attachment_name")
    private String attachmentName;

    @Column(name = "attachment_uri", length = 1000)
    private String attachmentUri;

    @Column(name = "attachment_type")
    private String attachmentType;

    // ---- datos de la reserva (nullable para no romper los tickets creados antes de esta version) ----
    @Column(name = "space")
    private String space; // espacio de la escuela: "Sala de clases", "Biblioteca", etc.

    @Column(name = "room")
    private Integer room; // numero de sala (1 a 50); solo aplica a espacios con salas numeradas

    @Column(name = "reservation_date", length = 10)
    private String reservationDate; // fecha en formato AAAA-MM-DD

    @Column(name = "module_number")
    private Integer moduleNumber; // modulo horario (1 a 8)

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getOwner() { return owner; }
    public void setOwner(String owner) { this.owner = owner; }
    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
    public String getAttachmentName() { return attachmentName; }
    public void setAttachmentName(String attachmentName) { this.attachmentName = attachmentName; }
    public String getAttachmentUri() { return attachmentUri; }
    public void setAttachmentUri(String attachmentUri) { this.attachmentUri = attachmentUri; }
    public String getAttachmentType() { return attachmentType; }
    public void setAttachmentType(String attachmentType) { this.attachmentType = attachmentType; }
    public String getSpace() { return space; }
    public void setSpace(String space) { this.space = space; }
    public Integer getRoom() { return room; }
    public void setRoom(Integer room) { this.room = room; }
    public String getReservationDate() { return reservationDate; }
    public void setReservationDate(String reservationDate) { this.reservationDate = reservationDate; }
    public Integer getModuleNumber() { return moduleNumber; }
    public void setModuleNumber(Integer moduleNumber) { this.moduleNumber = moduleNumber; }
}
