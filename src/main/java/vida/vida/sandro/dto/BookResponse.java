package vida.vida.sandro.dto;

import java.time.LocalDateTime;

import lombok.Data;

@Data
public class BookResponse {
    private Long id;
    private String title;
    private String author;
    private String fileName;
    private String fileType;
    private Long fileSize;
    private String fileSizeFormatted;
    private LocalDateTime uploadedAt;
    
    public String getFileSizeFormatted() {
        if (fileSize == null) return "0 KB";
        double kb = fileSize / 1024.0;
        double mb = kb / 1024.0;
        if (mb >= 1) {
            return String.format("%.2f MB", mb);
        }
        return String.format("%.2f KB", kb);
    }
}
