package vida.vida.sandro.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import vida.vida.sandro.Entity.Book;

@Repository
public interface BookRepository extends JpaRepository<Book, Long> {
    List<Book> findByFileType(String fileType);
    List<Book> findByTitleContainingIgnoreCase(String title);
    Optional<Book> findByFilePath(String filePath);
    

}
