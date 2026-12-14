# ការពន្យល់លម្អិតអំពីកូដ Backend CRUD Category & Product (ភាសាខ្មែរ)
## (Comprehensive Guide to Backend Category & Product CRUD)

ឯកសារនេះត្រូវបានបង្កើតឡើងដើម្បីពន្យល់យ៉ាងក្បោះក្បាយ អំពីដំណើរការការងារ (Flow) ស្ថាបត្យកម្មកូដ (Architecture) និងកូដជាក់ស្តែងទាំងអស់នៃមុខងារ **CRUD Category (ប្រភេទផលិតផល)** និង **CRUD Product (ផលិតផល/ទំនិញ)** នៅក្នុងគម្រោង Backend (Spring Boot 3, Spring Data JPA, Spring Security, Hibernate)។

---

## តារាងមាតិកា (Table of Contents)
1. [ស្ថាបត្យកម្មទូទៅនៃ Backend (Architecture Overview)](#1-ស្ថាបត្យកម្មទូទៅនៃ-backend-architecture-overview)
2. [ផ្នែកទី ១៖ CRUD Category (ប្រភេទផលិតផល)](#2-ផ្នែកទី-១-crud-category-ប្រភេទផលិតផល)
   - 2.1 [Category Entity (`Category.java`)](#21-category-entity-categoryjava)
   - 2.2 [Category Repository (`CategoryRepository.java`)](#22-category-repository-categoryrepositoryjava)
   - 2.3 [Category DTOs (Request & Response)](#23-category-dtos-request--response)
   - 2.4 [Category Service & Business Logic (`CategoryServiceImpl.java`)](#24-category-service--business-logic-categoryserviceimpljava)
   - 2.5 [Category Controllers (Admin vs Public)](#25-category-controllers-admin-vs-public)
3. [ផ្នែកទី ២៖ CRUD Product (ផលិតផល/ទំនិញ)](#3-ផ្នែកទី-២-crud-product-ផលិតផលទំនិញ)
   - 3.1 [Product Entity & Variants (`Product.java`, `ProductVariant.java`)](#31-product-entity--variants-productjava-productvariantjava)
   - 3.2 [Product Repository & Advanced SQL Queries (`ProductRepository.java`)](#32-product-repository--advanced-sql-queries-productrepositoryjava)
   - 3.3 [Product DTOs (Validation & Requests)](#33-product-dtos-validation--requests)
   - 3.4 [Product Service & Complex Business Logic (`ProductServiceImpl.java`)](#34-product-service--complex-business-logic-productserviceimpljava)
   - 3.5 [Product Controllers (Admin vs Public Catalog)](#35-product-controllers-admin-vs-public-catalog)
4. [តារាងសង្ខេប API Endpoints ទាំងអស់ (API Reference Table)](#4-តារាងសង្ខេប-api-endpoints-ទាំងអស់-api-reference-table)
5. [ចំណុចពិសេស និងសុវត្ថិភាពទិន្នន័យ (Best Practices & Security)](#5-ចំណុចពិសេស-និងសុវត្ថិភាពទិន្នន័យ-best-practices--security)

---

## 1. ស្ថាបត្យកម្មទូទៅនៃ Backend (Architecture Overview)

Backend នេះប្រើប្រាស់ **Layered Architecture (ស្ថាបត្យកម្មបែងចែកស្រទាប់)** ស្តង់ដាររបស់ Spring Boot៖

```mermaid
flowchart TD
    Client["Client (Mobile / Frontend / Postman)"]
    
    subgraph Controller_Layer ["1. Controller Layer (REST Endpoints)"]
        PublicCat["CategoryController (/api/v1/categories)"]
        AdminCat["AdminCategoryController (/api/v1/admin/categories)"]
        PublicProd["ProductController (/api/v1/products)"]
        AdminProd["AdminProductController (/api/v1/admin/products)"]
    end

    subgraph Service_Layer ["2. Service Layer (Business Logic & Validation)"]
        CatService["CategoryServiceImpl"]
        ProdService["ProductServiceImpl"]
        VariantSync["ProductVariantSync"]
    end

    subgraph Repository_Layer ["3. Repository Layer (Spring Data JPA)"]
        CatRepo["CategoryRepository"]
        ProdRepo["ProductRepository"]
        VarRepo["ProductVariantRepository"]
    end

    subgraph Database_Layer ["4. Database (PostgreSQL / MySQL)"]
        DBCat[("categories table")]
        DBProd[("products table")]
        DBVar[("product_variants table")]
    end

    Client -->|HTTP Public Requests| PublicCat
    Client -->|HTTP Public Requests| PublicProd
    Client -->|JWT Bearer + ADMIN Role| AdminCat
    Client -->|JWT Bearer + ADMIN Role| AdminProd

    PublicCat --> CatService
    AdminCat --> CatService
    PublicProd --> ProdService
    AdminProd --> ProdService

    ProdService --> VariantSync
    VariantSync --> ProdRepo

    CatService --> CatRepo
    ProdService --> ProdRepo
    ProdService --> VarRepo
    ProdService --> CatRepo

    CatRepo --> DBCat
    ProdRepo --> DBProd
    VarRepo --> DBVar
```

### ការបែងចែកសិទ្ធិចូលប្រើប្រាស់ (Security & Authorization)
- **Public Endpoints (`/api/v1/categories/**`, `/api/v1/products/**`)**៖ អ្នកប្រើប្រាស់ទូទៅ ឬអតិថិជន (Shoppers) អាចចូលមើល Category និង Product បានដោយពុំចាំបាច់ Login ឡើយ។
- **Admin Endpoints (`/api/v1/admin/**`)**៖ ត្រូវបានការពារដោយ `@PreAuthorize("hasRole('ADMIN')")`។ អ្នកដែលស្នើសុំ (Request) ត្រូវតែមាន Access Token (JWT) ដែលមាន Role ជា `ROLE_ADMIN`។

---

## 2. ផ្នែកទី ១៖ CRUD Category (ប្រភេទផលិតផល)

### 2.1 Category Entity (`Category.java`)
ឯកសារកូដ៖ `src/main/java/com/ecomerceshopeonline/ecomercewepapp/entity/Category.java`

```java
@Entity
@Table(
        name = "categories",
        uniqueConstraints = @UniqueConstraint(name = "uk_categories_name", columnNames = "name")
)
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
public class Category extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, length = 120)
    private String name;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(name = "enabled", nullable = false)
    @Builder.Default
    private boolean enabled = true;

    @Column(name = "sort_order", nullable = false)
    @ColumnDefault("0")
    @Builder.Default
    private int sortOrder = 0;

    @OneToMany(mappedBy = "category")
    @Builder.Default
    private List<Product> products = new ArrayList<>();
}
```

#### ការពន្យល់លម្អិតអំពី Attribute នីមួយៗ៖
1. **`uniqueConstraints = @UniqueConstraint(name = "uk_categories_name", columnNames = "name")`**:
   - កម្រិត database មិនអនុញ្ញាតឱ្យមានឈ្មោះ Category ដូចគ្នាឡើយ (Unique)។
2. **`id`**: លេខសម្គាល់ចម្បង (Primary Key) ដែលកើនឡើងដោយស្វ័យប្រវត្តិ (Auto-increment `IDENTITY`)។
3. **`name`**: ឈ្មោះប្រភេទផលិតផល (ប្រវែងអតិបរមា 120 តួអក្សរ, មិនអាចទទេរ `nullable = false`)។
4. **`description`**: ការពិពណ៌នាអំពីប្រភេទផលិតផល (ប្រភេទ `TEXT` អាចផ្ទុកអក្សរបានច្រើន)។
5. **`imageUrl`**: តំណភ្ជាប់ URL រូបភាពតំណាង Category។
6. **`enabled`**: ស្ថានភាព បើក (`true`) ឬ បិទ (`false`)។ ប្រសិនបើបិទ (hidden) អតិថិជននឹងមើលមិនឃើញឡើយ។
7. **`sortOrder`**: លេខរៀងសម្រាប់តម្រៀបលំដាប់លើ UI (Move Up / Move Down)។ លេខរៀងតូចជាងគេ នឹងត្រូវបង្ហាញមុនគេ។
8. **`@OneToMany(mappedBy = "category")`**: ទំនាក់ទំនងរវាង Category មួយ ទៅកាន់ Products ជាច្រើន (One Category has Many Products)។

---

### 2.2 Category Repository (`CategoryRepository.java`)
ឯកសារកូដ៖ `src/main/java/com/ecomerceshopeonline/ecomercewepapp/repository/CategoryRepository.java`

```java
@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {

    Optional<Category> findByName(String name);

    Page<Category> findByEnabledTrue(Pageable pageable);

    boolean existsByName(String name);

    @Query("SELECT c.id, c.sortOrder FROM Category c ORDER BY c.sortOrder ASC, c.name ASC, c.id ASC")
    List<Object[]> findDisplayOrder();

    @Query("SELECT COALESCE(MAX(c.sortOrder), -1) FROM Category c")
    int findMaxSortOrder();

    @Modifying
    @Query("UPDATE Category c SET c.sortOrder = :sortOrder WHERE c.id = :id")
    int updateSortOrder(@Param("id") Long id, @Param("sortOrder") int sortOrder);
}
```

#### ការពន្យល់ Query នីមួយៗ៖
- `findByEnabledTrue(Pageable pageable)`: ទាញយកតែ Category ណាដែលសកម្ម (`enabled = true`) សម្រាប់បង្ហាញលើទំព័រដើម ឬបញ្ជីទិញទំនិញរបស់អតិថិជន។
- `existsByName(String name)`: ពិនិត្យយ៉ាងលឿនថាតើមានឈ្មោះនេះក្នុង Database រួចហើយឬនៅ ដើម្បីការពារបញ្ហាឈ្មោះជាន់គ្នា។
- `findDisplayOrder()`: ទាញយក `id` និង `sortOrder` ទាំងអស់តាមលំដាប់ ASC ដើម្បីយកទៅប្រើប្រាស់ក្នុងការដោះដូរលំដាប់ (Reordering / Move Up / Down)។
- `findMaxSortOrder()`: ស្វែងរកលេខ `sortOrder` ធំជាងគេបំផុត បើគ្មានសោះនឹងប្រគល់តម្លៃ `-1`។ នៅពេលបង្កើត Category ថ្មី វានឹងយក `max + 1` ដើម្បីឱ្យ Category ថ្មីនោះនៅចុងគេបង្អស់។
- `updateSortOrder()`: ធ្វើបច្ចុប្បន្នភាពកែប្រែ `sortOrder` ដោយផ្ទាល់តាមរយៈ SQL Update Query។

---

### 2.3 Category DTOs (Data Transfer Objects)

#### `CategoryRequest.java`:
```java
public record CategoryRequest(
        @NotBlank(message = "Category name is required")
        @Size(max = 120, message = "Category name must be at most 120 characters")
        String name,

        String description,

        @Size(max = 500, message = "Image URL must be at most 500 characters")
        String imageUrl,

        Boolean enabled
) {}
```
- `@NotBlank`: បញ្ជាក់ថាឈ្មោះ Category មិនអាចទទេ ឬជាចន្លោះទំនេរ (whitespace) បានឡើយ។
- `enabled`: បើ client មិនបញ្ជូនមក (`null`) នោះពេលបង្កើតថ្មី Default គឺ `true`។

---

### 2.4 Category Service & Business Logic (`CategoryServiceImpl.java`)

```java
@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final CategoryMapper categoryMapper;
```

#### ១. មើលបញ្ជី Category ជាសាធារណៈ (`browse`)
```java
@Override
@Transactional(readOnly = true)
public PageResponse<CategoryResponse> browse(Pageable pageable) {
    return PageResponse.from(
            categoryRepository.findByEnabledTrue(withTiebreaker(pageable)), categoryMapper::toResponse);
}
```
- **ការពន្យល់**៖ ទាញយកតែ Categories ដែល `enabled = true`។ `withTiebreaker(pageable)` ជួយធានាថា បើ Category មានលេខ `sortOrder` ស្មើគ្នា វានឹងតម្រៀបតាមឈ្មោះ (Alphabetical) ដោយស្វ័យប្រវត្តិ មិនឱ្យច្របូកច្របល់ពេលប្តូរទំព័រ (Pagination)។

#### ២. មើលព័ត៌មានលម្អិត Category មួយ (`getPublic`)
```java
@Override
@Transactional(readOnly = true)
public CategoryResponse getPublic(Long id) {
    Category category = require(id);
    if (!category.isEnabled()) {
        throw ResourceNotFoundException.of("Category", id);
    }
    return categoryMapper.toResponse(category);
}
```
- **ការពន្យល់**៖ បើ Category នោះត្រូវបាន Admin បិទ (`enabled = false`) នោះ API នឹងបោះ `ResourceNotFoundException` (HTTP 404) ហាក់បីដូចជាគ្មាន Category នេះក្នុងប្រព័ន្ធអ៊ីចឹង ដើម្បីរក្សាការសម្ងាត់កុំឱ្យភ្ញៀវទូទៅដឹង។

#### ៣. បង្កើត Category ថ្មី (`create`) - *Admin Only*
```java
@Override
@Transactional
public CategoryResponse create(CategoryRequest request) {
    String name = request.name().trim();
    if (categoryRepository.existsByName(name)) {
        throw new ConflictException("A category named '" + name + "' already exists");
    }
    Category category = categoryMapper.toEntity(request);
    // Category ថ្មី ត្រូវបានដាក់ទៅលំដាប់ចុងក្រោយបង្អស់ជានិច្ច
    category.setSortOrder(categoryRepository.findMaxSortOrder() + 1);
    return categoryMapper.toResponse(categoryRepository.save(category));
}
```
- **Flow ដំណើរការ**៖
  1. Trim កាត់ចន្លោះទំនេរមុខក្រោយនៃ `name`។
  2. ឆែកជាមួយ `existsByName(name)` បើមានរួចហើយ បោះ `ConflictException` (HTTP 409)។
  3. គណនា `sortOrder` ថ្មីដោយយក `findMaxSortOrder() + 1`។
  4. រក្សាទុក (`save`) ចូល Database រួច Map ទៅជា `CategoryResponse` ផ្ញើត្រឡប់ទៅវិញ។

#### ៤. កែប្រែ Category (`update`) - *Admin Only*
```java
@Override
@Transactional
public CategoryResponse update(Long id, CategoryRequest request) {
    Category category = require(id);
    String name = request.name().trim();
    // អនុញ្ញាតឱ្យរក្សាទុកឈ្មោះដដែល ប៉ុន្តែបើប្តូរឈ្មោះថ្មី ហើយឈ្មោះថ្មីនោះជាន់ជាមួយ Category ផ្សេង គឺមិនអនុញ្ញាតឡើយ
    if (!category.getName().equalsIgnoreCase(name) && categoryRepository.existsByName(name)) {
        throw new ConflictException("A category named '" + name + "' already exists");
    }
    categoryMapper.apply(request, category);
    return categoryMapper.toResponse(categoryRepository.save(category));
}
```

#### ៥. បើក/បិទ ដំណើរការ Category (`setEnabled`) - *Admin Only*
```java
@Override
@Transactional
public CategoryResponse setEnabled(Long id, boolean enabled) {
    Category category = require(id);
    category.setEnabled(enabled);
    return categoryMapper.toResponse(categoryRepository.save(category));
}
```

#### ៦. ប្តូរលំដាប់ Category ឡើងលើ ឬចុះក្រោម (`move`) - *Admin Only*
```java
@Override
@Transactional
public CategoryResponse move(Long id, MoveDirection direction) {
    DisplayOrder.move(categoryRepository.findDisplayOrder(), id, direction, "Category",
            categoryRepository::updateSortOrder);
    return categoryMapper.toResponse(require(id));
}
```
- **ការពន្យល់**៖ បញ្ជូនទិសដៅ `UP` ឬ `DOWN`។ Helper Class `DisplayOrder` នឹងស្វែងរក Category ជិតខាង ហើយផ្លាស់ប្តូរលេខ `sortOrder` រវាង Category ទាំងពីរ (Swap positions)។ បើវានៅលើគេបង្អស់ហើយចុច UP ឬនៅក្រោមគេបង្អស់ហើយចុច DOWN ប្រព័ន្ធនឹងបោះ HTTP 400 Bad Request។

#### ៧. លុប Category (`delete`) - *Admin Only & Data Protection*
```java
@Override
@Transactional
public void delete(Long id) {
    Category category = require(id);
    if (productRepository.existsByCategoryId(id)) {
        throw new ConflictException(
                "This category still has products. Move or delete them first, "
                        + "or disable the category instead.");
    }
    categoryRepository.delete(category);
}
```
- **ចំណុចពិសេសផ្នែកសុវត្ថិភាពទិន្នន័យ (Foreign Key Protection)**៖ មិនអនុញ្ញាតឱ្យលុប Category ដែលកំពុងមាន Products នៅក្នុងនោះដាច់ខាត! បើនៅតែមាន Product វានឹងបោះ `ConflictException` (HTTP 409) ប្រាប់ឱ្យ Admin ដក Products ចេញសិន ឬបិទ Category នោះជំនួសវិញ (`setEnabled=false`)។

---

### 2.5 Category Controllers

#### Public Controller (`CategoryController.java`):
- `GET /api/v1/categories`: មើលបញ្ជី Category (Pagination, Sort ASC តាម `sortOrder`)។
- `GET /api/v1/categories/{id}`: មើល Category តាមរយៈ ID។

#### Admin Controller (`AdminCategoryController.java`):
- គ្រប់គ្រងដោយ `@PreAuthorize("hasRole('ADMIN')")`
- `GET /api/v1/admin/categories`: មើល Categories ទាំងអស់ (រាប់បញ្ចូលទាំងអាដែល disabled)។
- `GET /api/v1/admin/categories/{id}`: មើល Category ណាមួយ។
- `POST /api/v1/admin/categories`: បង្កើត Category ថ្មី (HTTP 201 Created)។
- `PUT /api/v1/admin/categories/{id}`: កែប្រែព័ត៌មាន Category។
- `PATCH /api/v1/admin/categories/{id}/status?enabled=true/false`: បើក/បិទ Category។
- `PATCH /api/v1/admin/categories/{id}/move?direction=UP|DOWN`: រំកិលលំដាប់ឡើងលើ/ចុះក្រោម។
- `DELETE /api/v1/admin/categories/{id}`: លុប Category (លុបបានលុះត្រាតែគ្មានទំនិញនៅខាងក្នុង)។

---

## 3. ផ្នែកទី ២៖ CRUD Product (ផលិតផល/ទំនិញ)

### 3.1 Product Entity & Variants (`Product.java`)
ឯកសារកូដ៖ `src/main/java/com/ecomerceshopeonline/ecomercewepapp/entity/Product.java`

```java
@Entity
@Table(
        name = "products",
        uniqueConstraints = @UniqueConstraint(name = "uk_products_sku", columnNames = "sku"),
        indexes = {
                @Index(name = "idx_products_category", columnList = "category_id"),
                @Index(name = "idx_products_name", columnList = "name"),
                @Index(name = "idx_products_sort_order", columnList = "sort_order, id")
        }
)
public class Product extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @Column(name = "sku", nullable = false, length = 64)
    private String sku; // លេខកូដសម្គាល់ទំនិញ (មិនអាចជាន់គ្នា)

    @Column(name = "price", nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(name = "discount_percent", nullable = false)
    private Integer discountPercent = 0;

    @Column(name = "discount_start_date")
    private LocalDate discountStartDate;

    @Column(name = "discount_end_date")
    private LocalDate discountEndDate;

    @Column(name = "stock_quantity", nullable = false)
    private Integer stockQuantity = 0;

    @Column(name = "image_url", length = 500)
    private String imageUrl; // រូបភាពមេ (Thumbnail)

    // បណ្តុំរូបភាពបន្ថែម (Gallery)
    @ElementCollection
    @CollectionTable(name = "product_gallery_images", joinColumns = @JoinColumn(name = "product_id"))
    @OrderColumn(name = "position")
    @BatchSize(size = 50)
    private List<String> galleryUrls = new ArrayList<>();

    // ឈ្មោះជម្រើស ដូចជា [Color, Size, Storage]
    @ElementCollection
    @CollectionTable(name = "product_option_names", joinColumns = @JoinColumn(name = "product_id"))
    @OrderColumn(name = "position")
    @BatchSize(size = 50)
    private List<String> optionNames = new ArrayList<>();

    // បន្សំនៃជម្រើស (Variants) ដូចជា [Red - XL], [Black - M]
    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL)
    @OrderBy("position ASC, id ASC")
    @BatchSize(size = 50)
    private List<ProductVariant> variants = new ArrayList<>();

    @Column(name = "enabled", nullable = false)
    private boolean enabled = true;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder = 0;
```

#### Logic គណនាការបញ្ចុះតម្លៃ (Discount Business Logic):
```java
public boolean isDiscountActive() {
    return discountPercent != null && discountPercent > 0
            && ((discountStartDate != null && discountEndDate != null
                    && !LocalDate.now().isBefore(discountStartDate)
                    && !LocalDate.now().isAfter(discountEndDate))
                || (discountStartDate == null && discountEndDate == null
                    && (discountExpiresAt == null || discountExpiresAt.isAfter(LocalDateTime.now()))));
}

public BigDecimal discountedPrice(BigDecimal originalPrice) {
    if (originalPrice == null || !isDiscountActive()) {
        return originalPrice;
    }
    return originalPrice
            .multiply(BigDecimal.valueOf(100 - discountPercent))
            .divide(BigDecimal.valueOf(100), 2, java.math.RoundingMode.HALF_UP);
}
```
- `isDiscountActive()`: ពិនិត្យមើលថាតើការបញ្ចុះតម្លៃមានប្រសិទ្ធភាពដែរឬទេ ដោយផ្ទៀងផ្ទាត់កាលបរិច្ឆេទបច្ចុប្បន្ន (`LocalDate.now()`) ថាតើស្ថិតនៅចន្លោះ `discountStartDate` និង `discountEndDate` ឬអត់។
- `discountedPrice()`: គណនាតម្លៃលក់ជាក់ស្តែងក្រោយបញ្ចុះតម្លៃ រួចបង្គត់ ២ ខ្ទង់ក្បៀស (`HALF_UP`)។

---

### 3.2 Product Repository & Advanced SQL Queries (`ProductRepository.java`)

```java
@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    Optional<Product> findBySku(String sku);
    boolean existsBySku(String sku);
    boolean existsByNameIgnoreCase(String name);

    // Query សម្រាប់ Search & Filter របស់ Shoppers
    @Query(value = """
            SELECT p FROM Product p
            JOIN FETCH p.category c
            WHERE p.enabled = true
              AND (:categoryId IS NULL OR c.id = :categoryId)
              AND (:search IS NULL OR LOWER(p.name) LIKE LOWER(CONCAT('%', CAST(:search AS String), '%')))
              AND (:minPrice IS NULL OR p.price >= :minPrice)
              AND (:maxPrice IS NULL OR p.price <= :maxPrice)
            """,
            countQuery = """
            SELECT COUNT(p) FROM Product p
            WHERE p.enabled = true
              AND (:categoryId IS NULL OR p.category.id = :categoryId)
              AND (:search IS NULL OR LOWER(p.name) LIKE LOWER(CONCAT('%', CAST(:search AS String), '%')))
              AND (:minPrice IS NULL OR p.price >= :minPrice)
              AND (:maxPrice IS NULL OR p.price <= :maxPrice)
            """)
    Page<Product> browse(@Param("search") String search,
                         @Param("categoryId") Long categoryId,
                         @Param("minPrice") BigDecimal minPrice,
                         @Param("maxPrice") BigDecimal maxPrice,
                         Pageable pageable);

    // Atomic SQL Decrement Stock ដើម្បីការពារ Race Condition ពេល Checkout
    @Modifying
    @Query("""
            UPDATE Product p
               SET p.stockQuantity = p.stockQuantity - :quantity
             WHERE p.id = :productId
               AND p.stockQuantity >= :quantity
            """)
    int decrementStock(@Param("productId") Long productId, @Param("quantity") int quantity);
```

#### ចំណុចសំខាន់ៗនៃ Queries៖
1. **`browse(...)` Query**:
   - ប្រើ `JOIN FETCH p.category` ដើម្បីទាញយក Category មកជាមួយក្នុង 1 Query ជៀសវាងបញ្ហា N+1 Select Problem។
   - គាំទ្រ Dynamic Filter៖ បើ `search`, `categoryId`, `minPrice`, `maxPrice` ត្រូវបានបញ្ជូនមកជា `null` នោះលក្ខខណ្ឌនោះនឹងត្រូវរំលង។
2. **`decrementStock(...)` (Atomic Concurrency Safe)**:
   - នៅពេលមាន Order ទិញទំនិញច្រើនក្នុងពេលដំណាលគ្នា (Concurrent Checkouts) កូដមិនប្រើ Java Read-Modify-Write ទេ តែប្រើ SQL Atomic Update ដោយមានលក្ខខណ្ឌ `WHERE p.stockQuantity >= :quantity`។
   - ប្រសិនបើស្តុកមិនគ្រប់គ្រាន់ SQL នឹងប្រគល់ return value = 0 (Rows affected) ធ្វើឱ្យ Service ដឹងភ្លាមថាទំនិញអស់ស្តុក មិនឱ្យលក់លើសចំនួន (Overselling) ឡើយ។

---

### 3.3 Product DTOs (`ProductRequest.java`)

```java
public record ProductRequest(
        @NotNull(message = "Category is required")
        Long categoryId,

        @NotBlank(message = "Product name is required")
        @Size(max = 200, message = "Product name must be at most 200 characters")
        String name,

        String description,

        @NotBlank(message = "SKU is required")
        @Size(max = 64, message = "SKU must be at most 64 characters")
        String sku,

        @NotNull(message = "Price is required")
        @DecimalMin(value = "0.00", message = "Price cannot be negative")
        @Digits(integer = 10, fraction = 2, message = "Price must have at most 2 decimal places")
        BigDecimal price,

        @Min(value = 0, message = "Discount cannot be negative")
        @Max(value = 100, message = "Discount cannot exceed 100 percent")
        Integer discountPercent,

        @NotNull(message = "Stock quantity is required")
        @Min(value = 0, message = "Stock quantity cannot be negative")
        Integer stockQuantity,

        @Size(max = 500, message = "Image URL must be at most 500 characters")
        String imageUrl,

        @Size(max = 8, message = "A product can have at most 8 extra images")
        List<String> galleryUrls,

        Boolean enabled,

        @Size(max = 3, message = "A product can have at most 3 options")
        List<String> optionNames,

        @Size(max = 100, message = "A product can have at most 100 variants")
        List<@Valid VariantRequest> variants,

        BigDecimal shopRating,
        String shopRatingLabel
) {}
```
- មាន Validation តឹងរ៉ឹង៖ តម្លៃមិនអាចអវិជ្ជមាន (`@DecimalMin("0.00")`), Discount មិនអាចលើស 100%, រូបភាពបន្ថែមបានច្រើនបំផុត 8 សន្លឹក, Options បានច្រើនបំផុត 3 (ឧទាហរណ៍ Color, Size, Storage), និង Variants បានច្រើនបំផុត 100។

---

### 3.4 Product Service & Complex Business Logic (`ProductServiceImpl.java`)

#### ១. មើលបញ្ជីទំនិញជាសាធារណៈ (`browse`)
```java
@Override
@Transactional(readOnly = true)
public PageResponse<ProductResponse> browse(String search, Long categoryId,
                                            BigDecimal minPrice, BigDecimal maxPrice,
                                            Pageable pageable) {
    if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
        throw new BadRequestException("minPrice cannot be greater than maxPrice");
    }
    Page<Product> page = productRepository.browse(blankToNull(search), categoryId, minPrice, maxPrice,
            withTiebreaker(withRatingSort(pageable)));

    Long currentUserId = currentUserId();
    List<Long> productIds = page.getContent().stream().map(Product::getId).toList();
    Set<Long> likedIds = currentUserId != null && !productIds.isEmpty()
            ? likeRepository.findLikedProductIds(currentUserId, productIds)
            : Collections.emptySet();

    return PageResponse.from(page, product -> {
        long likeCount = likeRepository.countByProductId(product.getId());
        boolean liked = likedIds.contains(product.getId());
        return productMapper.toPublicResponse(product, likeCount, liked);
    });
}
```
- **លក្ខណៈពិសេស**៖
  - ផ្ទៀងផ្ទាត់ `minPrice` មិនឱ្យធំជាង `maxPrice`។
  - ពិនិត្យមើល User បច្ចុប្បន្នដែលបាន Login ថាតើបាន Like លើផលិតផលទាំងនោះឬនៅ (`liked = true/false`) ព្រមទាំងរាប់ចំនួន Like ទាំងអស់លើទំនិញនីមួយៗ (`likeCount`)។

#### ២. បង្កើតផលិតផលថ្មី (`create`) - *Admin Only*
```java
@Override
@Transactional
public ProductResponse create(ProductRequest request) {
    String sku = request.sku().trim();
    if (productRepository.existsBySku(sku)) {
        throw new ConflictException("A product with SKU '" + sku + "' already exists");
    }
    String name = request.name().trim();
    if (productRepository.existsByNameIgnoreCase(name)) {
        throw new ConflictException("A Product with name " + name + " already exists");
    }

    Category category = requireCategory(request.categoryId());
    List<String> optionNames = cleanOptionNames(request.optionNames());
    List<VariantRequest> variantRequests =
            request.variants() == null ? List.of() : request.variants();
    validateVariants(optionNames, variantRequests);
    requireVariantSkusFree(variantRequests, Set.of());

    Product product = productMapper.toEntity(request, category);
    product.getOptionNames().addAll(optionNames);
    for (int i = 0; i < variantRequests.size(); i++) {
        ProductVariant variant = ProductVariant.builder().product(product).position(i).build();
        productMapper.applyVariant(variantRequests.get(i), variant);
        product.getVariants().add(variant);
    }
    // ផលិតផលថ្មី ត្រូវឡើងទៅលើគេបង្អស់ក្នុងបញ្ជី
    product.setSortOrder(productRepository.findMinSortOrder() - 1);
    
    // បើមាន Variants នោះតម្លៃ (Price) និងស្តុក (Stock) របស់ Product មេ នឹងត្រូវគណនាចេញពី Variants ទាំងនោះ
    variantSync.applyToProduct(product);
    return productMapper.toResponse(productRepository.save(product));
}
```
- **ជំហានដំណើរការ (Step-by-Step Flow)**៖
  1. ឆែក Unique SKU និង Unique Name (IgnoreCase)។
  2. ឆែកមើល Category ID ថាតើមានពិតមែនឬអត់ (`requireCategory`)។
  3. ផ្ទៀងផ្ទាត់ Options និង Variants (SKU របស់ Variants មិនអាចជាន់គ្នាជាមួយ Variants ផ្សេង ឬទំនិញដទៃ)។
  4. កំណត់ `sortOrder = minSortOrder - 1` ដើម្បីឱ្យផលិតផលថ្មីបង្ហាញនៅលើគេបង្អស់ (Top Slot)។
  5. ហៅ `variantSync.applyToProduct(product)`៖ បើទំនិញមាន Variants នោះតម្លៃទាបបំផុត និងផលបូកស្តុកទាំងអស់នៃ Variants នឹងត្រូវ Sync ចូល Product មេ។
  6. រក្សាទុក (`save`) ចូល Database។

#### ៣. កែប្រែព័ត៌មានទំនិញ (`update`) - *Admin Only*
```java
@Override
@Transactional
public ProductResponse update(Long id, ProductRequest request) {
    Product product = requireWithCategory(id);
    String sku = request.sku().trim();
    if (!product.getSku().equalsIgnoreCase(sku) && productRepository.existsBySku(sku)) {
        throw new ConflictException("A product with SKU '" + sku + "' already exists");
    }
    Category category = requireCategory(request.categoryId());
    List<String> optionNames = request.optionNames() == null
            ? List.copyOf(product.getOptionNames())
            : cleanOptionNames(request.optionNames());

    if (request.variants() == null) {
        // រក្សាទុក Variants ដដែល
        productMapper.apply(request, category, product);
        replaceOptionNames(product, optionNames);
    } else {
        // Update, បង្កើតថ្មី, ឬ disable variants ទៅតាម request
        updateVariants(product, request, category, optionNames);
    }

    variantSync.applyToProduct(product);
    return productMapper.toResponse(productRepository.save(product));
}
```

#### ៤. កំណត់ការបញ្ចុះតម្លៃ (`setDiscount`) - *Admin Only*
```java
@Override
@Transactional
public ProductResponse setDiscount(Long id, DiscountRequest request) {
    Product product = requireWithCategory(id);
    product.setDiscountPercent(request.discountPercent());
    if (request.discountPercent() > 0
            && (request.discountStartDate() == null || request.discountEndDate() == null)) {
        throw new BadRequestException("Start date and end date are required for an active discount");
    }
    if (request.discountPercent() > 0
            && request.discountEndDate().isBefore(request.discountStartDate())) {
        throw new BadRequestException("End date cannot be before start date");
    }
    product.setDiscountStartDate(request.discountPercent() > 0 ? request.discountStartDate() : null);
    product.setDiscountEndDate(request.discountPercent() > 0 ? request.discountEndDate() : null);
    product.setDiscountExpiresAt(null);
    return productMapper.toResponse(product);
}
```
- **Validation**៖ ប្រសិនបើដាក់ `discountPercent > 0` ត្រូវតែមាន `discountStartDate` និង `discountEndDate` ហើយថ្ងៃបញ្ចប់មិនអាចមុនថ្ងៃចាប់ផ្តើមឡើយ។

#### ៥. លុបទំនិញ (`delete`) - *Admin Only & Order History Safety*
```java
@Override
@Transactional
public void delete(Long id) {
    Product product = requireWithCategory(id);

    // ប្រសិនបើទំនិញនេះធ្លាប់មានអតិថិជនបញ្ជាទិញ (Order) កន្លងមក គឺដាច់ខាតមិនឱ្យលុបឡើយ
    if (orderItemRepository.existsByProductId(id)) {
        throw new ConflictException(
                "This product appears in past orders and cannot be deleted. Disable it instead.");
    }
    // លុបធាតុចេញពីកន្ត្រកទំនិញ (Cart Items) ដោយសារ Cart ជារបស់បណ្តោះអាសន្ន
    cartItemRepository.deleteByProductId(id);
    // លុប Reviews
    reviewRepository.bulkDeleteByProductId(id);
    // លុប Product (Variants នឹងត្រូវលុបតាម cascade)
    productRepository.delete(product);
}
```
- **Data Protection ដ៏រឹងមាំ**៖ ប្រសិនបើទំនិញធ្លាប់មានក្នុង Order របស់អតិថិជន ប្រព័ន្ធនឹងហាមឃាត់មិនឱ្យលុបដាច់ខាត (`ConflictException`) ដើម្បីកុំឱ្យបាត់បង់ប្រវត្តិបញ្ជាទិញ និងរបាយការណ៍គណនេយ្យ។ ក្នុងករណីនេះ Admin អាចត្រឹមតែ Disable វាប៉ុណ្ណោះ (`setEnabled(false)`)។

---

### 3.5 Product Controllers

#### Public Controller (`ProductController.java`):
- `GET /api/v1/products`: មើលបញ្ជីទំនិញ ដោយមាន Filter (`search`, `categoryId`, `minPrice`, `maxPrice`, `page`, `size`, `sort`)។
- `GET /api/v1/products/{id}`: មើលព័ត៌មានលម្អិតនៃទំនិញមួយ។

#### Admin Controller (`AdminProductController.java`):
- គ្រប់គ្រងដោយ `@PreAuthorize("hasRole('ADMIN')")`
- `GET /api/v1/admin/products`: មើលទំនិញទាំងអស់ (Search + Pagination)។
- `GET /api/v1/admin/products/{id}`: មើលទំនិញតាម ID។
- `POST /api/v1/admin/products`: បង្កើតទំនិញថ្មី (HTTP 201 Created)។
- `PUT /api/v1/admin/products/{id}`: កែប្រែព័ត៌មានទំនិញ។
- `PATCH /api/v1/admin/products/{id}/status?enabled=true/false`: បើក/បិទទំនិញ។
- `PATCH /api/v1/admin/products/{id}/discount`: កំណត់ភាគរយ និងកាលបរិច្ឆេទ Discount។
- `PATCH /api/v1/admin/products/{id}/move?direction=UP|DOWN`: រំកិលលំដាប់ផលិតផល។
- `DELETE /api/v1/admin/products/{id}`: លុបទំនិញ (លុបបានលុះត្រាតែមិនដែលធ្លាប់មានគេទិញ)។

---

## 4. តារាងសង្ខេប API Endpoints ទាំងអស់ (API Reference Table)

| ល.រ | Method | API Endpoint | សិទ្ធិ (Permission) | ការពិពណ៌នា (Description) |
|---|---|---|---|---|
| **Category APIs** | | | | |
| 1 | `GET` | `/api/v1/categories` | Public (គ្រប់គ្នា) | មើលបញ្ជី Category ដែលសកម្ម |
| 2 | `GET` | `/api/v1/categories/{id}` | Public (គ្រប់គ្នា) | មើលព័ត៌មាន Category មួយ |
| 3 | `GET` | `/api/v1/admin/categories` | `ADMIN` | Admin មើល Categories ទាំងអស់ |
| 4 | `GET` | `/api/v1/admin/categories/{id}` | `ADMIN` | Admin មើល Category មួយ |
| 5 | `POST` | `/api/v1/admin/categories` | `ADMIN` | បង្កើត Category ថ្មី |
| 6 | `PUT` | `/api/v1/admin/categories/{id}` | `ADMIN` | កែប្រែព័ត៌មាន Category |
| 7 | `PATCH` | `/api/v1/admin/categories/{id}/status` | `ADMIN` | បើក ឬ បិទ Category |
| 8 | `PATCH` | `/api/v1/admin/categories/{id}/move` | `ADMIN` | រំកិលលំដាប់ `UP` ឬ `DOWN` |
| 9 | `DELETE`| `/api/v1/admin/categories/{id}` | `ADMIN` | លុប Category (បើគ្មាន Product នៅខាងក្នុង) |
| **Product APIs** | | | | |
| 10| `GET` | `/api/v1/products` | Public (គ្រប់គ្នា) | មើលទំនិញ (Filter, Search, Price) |
| 11| `GET` | `/api/v1/products/{id}` | Public (គ្រប់គ្នា) | មើលព័ត៌មានទំនិញមួយ |
| 12| `GET` | `/api/v1/admin/products` | `ADMIN` | Admin មើលទំនិញទាំងអស់ |
| 13| `GET` | `/api/v1/admin/products/{id}` | `ADMIN` | Admin មើលទំនិញមួយ |
| 14| `POST` | `/api/v1/admin/products` | `ADMIN` | បង្កើតទំនិញថ្មី (មាន Variants/Options) |
| 15| `PUT` | `/api/v1/admin/products/{id}` | `ADMIN` | កែប្រែព័ត៌មានទំនិញ |
| 16| `PATCH` | `/api/v1/admin/products/{id}/status` | `ADMIN` | បើក ឬ បិទទំនិញ |
| 17| `PATCH` | `/api/v1/admin/products/{id}/discount` | `ADMIN` | កំណត់ការបញ្ចុះតម្លៃ (%) |
| 18| `PATCH` | `/api/v1/admin/products/{id}/move` | `ADMIN` | រំកិលលំដាប់ទំនិញ `UP` ឬ `DOWN` |
| 19| `DELETE`| `/api/v1/admin/products/{id}` | `ADMIN` | លុបទំនិញ (លុះត្រាតែមិនដែលធ្លាប់ Order) |

---

## 5. ចំណុចពិសេស និងសុវត្ថិភាពទិន្នន័យ (Best Practices & Security)

1. **Transaction Integrity (`@Transactional`)**:
   - គ្រប់ Method ទាំងអស់ដែលធ្វើការសរសេរ (Write/Update/Delete) គឺដំណើរការក្រោម `@Transactional`។ បើមាន Error កើតឡើងនៅជំហានណាមួយ Database នឹងធ្វើការ **Rollback** ត្រឡប់ក្រោយវិញភ្លាមៗ មិនឱ្យទិន្នន័យខូចឡើយ។
2. **ការពារ Foreign Key Integrity (Data Safety)**:
   - Category មិនអាចលុបបានទេ បើនៅមាន Products។
   - Product មិនអាចលុបបានទេ បើមាននៅក្នុង OrderItem (ប្រវត្តិទិញទំនិញ)។ នេះជាស្តង់ដារ eCommerce ពិតប្រាកដ។
3. **ការពារការលក់លើសស្តុក (Atomic Decrement Stock)**:
   - ប្រើ Query Update ដោយមានលក្ខខណ្ឌ `WHERE stockQuantity >= :quantity` ដើម្បីការពារបញ្ហា Race Condition ពេលអតិថិជនច្រើននាក់ចុចទិញក្នុងវិនាទីដំណាលគ្នា។
4. **ការពារ Performance (Batch Size & Fetching)**:
   - ប្រើ `@BatchSize(size = 50)` លើ `galleryUrls`, `optionNames`, និង `variants` ជួយកាត់បន្ថយចំនួន Database Queries ពេល Load ទំនិញច្រើនទំព័រ (ដោះស្រាយ N+1 Problem)។
5. **UI Reordering Mechanism (Move UP / DOWN)**:
   - ប្រព័ន្ធមានមុខងារតម្រៀបលំដាប់ដោយផ្ទាល់ពី Admin Dashboard ដោយប្រើ `sortOrder`។ Category ថ្មីទៅចុងគេបង្អស់ (`maxSortOrder + 1`) ចំណែកឯ Product ថ្មីឡើងលើគេបង្អស់ (`minSortOrder - 1`)។

