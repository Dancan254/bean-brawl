@RestController
public class AuthorController {

    @Autowired AuthorRepository authorRepository;
    @Autowired BookRepository bookRepository;

    @GetMapping("/authors/popular")
    public List<Author> popular() {
        List<Author> result = new ArrayList<>();
        for (Author author : authorRepository.findAll()) {
            List<Book> books = bookRepository.findAll().stream()
                    .filter(b -> b.getAuthorId().equals(author.getId()))
                    .collect(Collectors.toList());
            int sold = 0;
            for (Book b : books) {
                sold += b.getCopiesSold();
            }
            if (sold > 10000) {
                author.setBooks(books);
                result.add(author);
            }
        }
        return result;
    }
}
