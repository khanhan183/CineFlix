package com.example.cineflix

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.content.Intent
import android.graphics.Color
import android.widget.*
import android.text.InputType
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.DocumentSnapshot
import com.bumptech.glide.Glide

class MainActivity : Activity() {
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val db by lazy { FirebaseFirestore.getInstance() }
    private lateinit var root: LinearLayout
    private lateinit var body: LinearLayout
    private var admin = false
    private var generation = 0
    private val uid get() = auth.currentUser!!.uid
    private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()
    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()
    private fun fail(e: Exception) = toast(e.localizedMessage ?: "Có lỗi xảy ra")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState); setContentView(R.layout.activity_main); root =
            findViewById(R.id.root); route()
    }

    private fun text(s: String, size: Float = 16f, parent: LinearLayout = body): TextView =
        TextView(this).apply {
            text = s; textSize = size; setTextColor(Color.WHITE); setPadding(
            0,
            dp(8),
            0,
            dp(8)
        ); parent.addView(this)
        }

    private fun button(s: String, parent: LinearLayout = body, action: () -> Unit) {
        parent.addView(Button(this).apply {
            text = s; isAllCaps = false; setOnClickListener { action() }
        })
    }

    private fun field(
        h: String,
        value: String = "",
        password: Boolean = false,
        parent: LinearLayout = body
    ): EditText = EditText(this).apply {
        hint = h; setText(value); setSingleLine(true); if (password) inputType =
        InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD; parent.addView(this)
    }

    private fun screen(title: String, nav: Boolean = true) {
        generation++; root.removeAllViews(); text(title, 30f, parent = root).apply {
            setTextColor(Color.rgb(229, 9, 20))

            setTypeface(
                android.graphics.Typeface.DEFAULT,
                android.graphics.Typeface.BOLD
            )

            letterSpacing = 0.04f

            setPadding(
                0,
                dp(8),
                0,
                dp(12)
            )
        }
        val scroll = ScrollView(this); body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }; scroll.addView(body); root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        if (nav && auth.currentUser != null) {

            val bar = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setBackgroundColor(Color.rgb(15, 15, 15))
                setPadding(0, dp(10), 0, dp(8))
                gravity = android.view.Gravity.CENTER
            }

            val line = android.view.View(this).apply {
                setBackgroundColor(Color.rgb(45, 45, 45))
            }

            root.addView(
                line,
                LinearLayout.LayoutParams(-1, dp(1))
            )

            root.addView(
                bar,
                LinearLayout.LayoutParams(-1, dp(72))
            )

            val labels = listOf(
                "Trang chủ",
                "Tìm kiếm",
                "Yêu thích",
                "Lịch sử",
                "Cá nhân"
            )

            val icons = listOf(
                "⌂",
                "⚲",
                "♡",
                "◷",
                "♙"
            )

            val actions = listOf<() -> Unit>(
                { home() },
                { search() },
                { saved("favorites") },
                { saved("history") },
                { profile() }
            )

            val selected = when {
                title.equals("CINEFLIX", true) -> 0
                title.contains("Tìm kiếm", true) -> 1
                title.contains("Kết quả", true) -> 1
                title.contains("Yêu thích", true) -> 2
                title.contains("Lịch sử", true) -> 3
                title.contains("Cá nhân", true) -> 4
                title.contains("Tài khoản", true) -> 4
                title.equals("Tôi", true) -> 4
                else -> -1
            }

            labels.forEachIndexed { index, label ->

                val itemColor = if (index == selected) {
                    Color.rgb(229, 9, 20)
                } else {
                    Color.rgb(170, 170, 170)
                }

                val item = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = android.view.Gravity.CENTER
                    setPadding(0, dp(4), 0, dp(4))
                    setOnClickListener {
                        actions[index]()
                    }
                }

                val icon = TextView(this).apply {
                    text = icons[index]
                    textSize = 28f
                    setTextColor(itemColor)
                    gravity = android.view.Gravity.CENTER
                    includeFontPadding = false
                }

                item.addView(
                    icon,
                    LinearLayout.LayoutParams(dp(32), dp(32))
                )

                val caption = TextView(this).apply {
                    text = label
                    textSize = 11f
                    setTextColor(itemColor)
                    gravity = android.view.Gravity.CENTER
                    setPadding(0, dp(5), 0, 0)
                    setSingleLine(true)
                }

                item.addView(caption)

                bar.addView(
                    item,
                    LinearLayout.LayoutParams(0, -1, 1f)
                )
            }
        }
    }

    private fun route() {
        if (auth.currentUser == null) {
            login(); return
        }; screen("CINEFLIX", false);
        val id = uid; db.collection("users").document(id).get().addOnSuccessListener {
            if (auth.currentUser?.uid != id) return@addOnSuccessListener; if (!it.exists()) {
            db.collection("users").document(id).set(
                mapOf(
                    "email" to (auth.currentUser?.email ?: ""),
                    "fullName" to "",
                    "role" to "user"
                )
            ).addOnSuccessListener { route() }.addOnFailureListener { fail(it); login() }
        } else {
            admin = it.getString("role") == "admin"; home()
        }
        }.addOnFailureListener { fail(it); login() }
    }

    private fun login(register: Boolean = false) {
        generation++
        root.removeAllViews()
        root.setBackgroundColor(Color.rgb(8, 8, 8))

        val scroll = ScrollView(this)
        scroll.isFillViewport = true

        body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = android.view.Gravity.TOP
            clipToPadding = false
            clipChildren = false
            setPadding(dp(24), 0, dp(24), dp(24))
        }

        scroll.addView(body)
        root.addView(scroll, LinearLayout.LayoutParams(-1, -1))

        val red = Color.rgb(229, 9, 20)

        fun rounded(color: Int, radius: Int = 10):
                android.graphics.drawable.GradientDrawable {
            return android.graphics.drawable.GradientDrawable().apply {
                setColor(color)
                cornerRadius = dp(radius).toFloat()
            }
        }

        fun space(height: Int) {
            body.addView(
                android.view.View(this),
                LinearLayout.LayoutParams(1, dp(height))
            )
        }

        fun label(
            value: String,
            size: Float,
            color: Int,
            center: Boolean = false,
            bold: Boolean = false
        ) {
            body.addView(TextView(this).apply {
                text = value
                textSize = size
                setTextColor(color)
                if (center) gravity = android.view.Gravity.CENTER
                if (bold) {
                    setTypeface(null, android.graphics.Typeface.BOLD)
                }
            })
        }

        fun loginField(hintText: String, type: Int): EditText {
            val input = EditText(this).apply {
                hint = hintText
                textSize = 15f
                setTextColor(Color.WHITE)
                setHintTextColor(Color.rgb(160, 160, 160))
                setSingleLine(true)
                inputType = type
                background = rounded(Color.rgb(35, 35, 35))
                setPadding(dp(16), 0, dp(16), 0)
            }

            body.addView(
                input,
                LinearLayout.LayoutParams(-1, dp(54))
            )
            space(14)
            return input
        }

        fun loginButton(
            title: String,
            primary: Boolean = false,
            action: () -> Unit
        ) {
            val btn = Button(this).apply {
                text = title
                textSize = 15f
                isAllCaps = false
                setTextColor(if (primary) Color.WHITE else red)
                background = rounded(
                    if (primary) red else Color.TRANSPARENT
                )
                setTypeface(null, android.graphics.Typeface.BOLD)
                setOnClickListener { action() }
            }

            body.addView(
                btn,
                LinearLayout.LayoutParams(-1, dp(50))
            )
        }

        val header = android.widget.FrameLayout(this)

// Ảnh nền điện ảnh
        val bgImage = ImageView(this).apply {
            setImageResource(R.drawable.login_bg)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }

        header.addView(
            bgImage,
            android.widget.FrameLayout.LayoutParams(-1, -1)
        )

// Lớp phủ đen nhẹ và chuyển màu ở dưới
        val overlay = android.view.View(this).apply {
            background = android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(
                    Color.argb(10, 0, 0, 0),
                    Color.argb(25, 0, 0, 0),
                    Color.rgb(8, 8, 8)
                )
            )
        }

        header.addView(
            overlay,
            android.widget.FrameLayout.LayoutParams(-1, -1)
        )

// Khung chứa logo và slogan
        val headerText = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = android.view.Gravity.CENTER
        }

// Logo CINEFLIX
        val logo = TextView(this).apply {
            setShadowLayer(8f, 0f, 3f, Color.BLACK)
            text = "CINEFLIX"
            textSize = 40f
            setTextColor(red)
            gravity = android.view.Gravity.CENTER
            setTypeface(
                android.graphics.Typeface.DEFAULT,
                android.graphics.Typeface.BOLD
            )
            setShadowLayer(5f, 0f, 2f, Color.BLACK)
        }

        headerText.addView(logo)

// Dòng slogan
        val slogan = TextView(this).apply {
            text = "Thế giới điện ảnh của bạn"
            textSize = 14f
            setTextColor(Color.WHITE)
            gravity = android.view.Gravity.CENTER
            setPadding(0, dp(8), 0, 0)
            setShadowLayer(5f, 0f, 2f, Color.BLACK)
        }

        headerText.addView(slogan)

        header.addView(
            headerText,
            android.widget.FrameLayout.LayoutParams(-1, -1)
        )

// Thêm header vào giao diện
        body.addView(
            header,
            LinearLayout.LayoutParams(-1, dp(260)).apply {
                leftMargin = -dp(24)
                rightMargin = -dp(24)
                topMargin = 0
                bottomMargin = dp(12)
            }
        )

        space(20)

        label(
            if (register) "Đăng ký" else "Đăng nhập",
            26f,
            Color.WHITE,
            false,
            true
        )

        space(22)

        val name = if (register) {
            loginField("Họ tên", InputType.TYPE_CLASS_TEXT)
        } else null

        val email = loginField(
            "Email",
            InputType.TYPE_CLASS_TEXT or
                    InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        )

        val pass = loginField(
            "Mật khẩu",
            InputType.TYPE_CLASS_TEXT or
                    InputType.TYPE_TEXT_VARIATION_PASSWORD
        )

        space(8)

        loginButton(
            if (register) "Tạo tài khoản" else "Đăng nhập",
            true
        ) {
            val e = email.text.toString().trim()
            val p = pass.text.toString()

            if (e.isBlank() || p.length < 6) {
                toast("Nhập email và mật khẩu ít nhất 6 ký tự")
                return@loginButton
            }

            val task = if (register) {
                auth.createUserWithEmailAndPassword(e, p)
            } else {
                auth.signInWithEmailAndPassword(e, p)
            }

            task.addOnSuccessListener {
                if (register) {
                    db.collection("users").document(uid).set(
                        mapOf(
                            "email" to e,
                            "fullName" to name!!.text.toString(),
                            "role" to "user"
                        )
                    ).addOnSuccessListener {
                        route()
                    }.addOnFailureListener {
                        fail(it)
                    }
                } else {
                    route()
                }
            }.addOnFailureListener {
                fail(it)
            }
        }

        if (!register) {
            space(8)

            loginButton("Quên mật khẩu?") {
                val e = email.text.toString().trim()

                if (e.isBlank()) {
                    toast("Nhập email trước")
                } else {
                    auth.sendPasswordResetEmail(e)
                        .addOnSuccessListener {
                            toast("Kiểm tra email")
                        }
                        .addOnFailureListener {
                            fail(it)
                        }
                }
            }
        }

        space(24)

        body.addView(android.view.View(this).apply {
            setBackgroundColor(Color.rgb(55, 55, 55))
        }, LinearLayout.LayoutParams(-1, dp(1)))

        space(24)

        label(
            if (register) "Bạn đã có tài khoản?"
            else "Bạn chưa có tài khoản?",
            14f,
            Color.LTGRAY,
            true
        )

        loginButton(
            if (register) "Đăng nhập ngay" else "Đăng ký ngay"
        ) {
            login(!register)
        }

        space(32)

        label("CineFlix © 2026", 12f, Color.GRAY, true)
    }

    private fun home() {
        screen("CINEFLIX")

        val red = Color.rgb(229, 9, 20)

        // Nút quản trị hệ thống
        if (admin) {
            val adminButton = TextView(this).apply {
                text = "⚙  Quản trị hệ thống"
                textSize = 14f
                setTextColor(red)
                gravity = android.view.Gravity.CENTER

                background =
                    android.graphics.drawable.GradientDrawable().apply {
                        setColor(Color.rgb(20, 20, 20))
                        cornerRadius = dp(10).toFloat()
                        setStroke(dp(1), red)
                    }

                setOnClickListener { manage() }
            }

            body.addView(
                adminButton,
                LinearLayout.LayoutParams(-1, dp(44)).apply {
                    bottomMargin = dp(16)
                }
            )
        }

        // Khung banner
        val bannerCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL

            background =
                android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.rgb(9, 9, 9))
                    cornerRadius = dp(14).toFloat()
                }

            clipToOutline = true
        }

        body.addView(
            bannerCard,
            LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(16)
            }
        )

        // Hình ảnh banner
        val banner = ImageView(this).apply {
            setImageResource(R.drawable.home_banner)
            scaleType = ImageView.ScaleType.CENTER_CROP
        }

        bannerCard.addView(
            banner,
            LinearLayout.LayoutParams(-1, dp(160))
        )

        // Nội dung bên dưới banner
        val bannerInfo = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(10), dp(16), dp(12))
        }

        bannerCard.addView(bannerInfo)

        val bannerTitle = TextView(this).apply {
            text = "Thế giới điện ảnh"
            textSize = 26f
            setTextColor(Color.WHITE)
            setTypeface(null, android.graphics.Typeface.BOLD)
        }

        bannerInfo.addView(bannerTitle)

        val bannerDescription = TextView(this).apply {
            text = "Khám phá những bộ phim yêu thích của bạn."
            textSize = 14f
            setTextColor(Color.LTGRAY)
            setPadding(0, dp(8), 0, dp(16))
        }

        bannerInfo.addView(bannerDescription)

        // Nút khám phá ngay
        val exploreButton = TextView(this).apply {
            text = "▶  Khám phá ngay"
            textSize = 15f
            setTextColor(Color.WHITE)
            setTypeface(null, android.graphics.Typeface.BOLD)
            gravity = android.view.Gravity.CENTER

            background =
                android.graphics.drawable.GradientDrawable().apply {
                    setColor(red)
                    cornerRadius = dp(8).toFloat()
                }

            setOnClickListener { search() }
        }

        bannerInfo.addView(
            exploreButton,
            LinearLayout.LayoutParams(dp(175), dp(44))
        )

        // Tiêu đề danh sách phim
        val section = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(12))
        }

        val sectionTitle = TextView(this).apply {
            text = "Khám phá phim"
            textSize = 22f
            setTextColor(Color.WHITE)
            setTypeface(null, android.graphics.Typeface.BOLD)
        }

        section.addView(
            sectionTitle,
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        val seeAll = TextView(this).apply {
            text = "Xem tất cả ›"
            textSize = 13f
            setTextColor(red)
            setOnClickListener { search() }
        }

        section.addView(seeAll)
        body.addView(section)

        // Tải danh sách phim từ Firebase
        loadMovies("")
    }

    private fun search() {

        screen("Tìm kiếm")

        // Khung tìm kiếm
        val searchBox = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL

            setPadding(dp(14), 0, dp(14), 0)

            background =
                android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.rgb(35, 35, 35))
                    cornerRadius = dp(12).toFloat()
                    setStroke(dp(1), Color.rgb(55, 55, 55))
                }
        }

        body.addView(
            searchBox,
            LinearLayout.LayoutParams(-1, dp(52)).apply {
                topMargin = dp(12)
                bottomMargin = dp(12)
            }
        )

        // Biểu tượng tìm kiếm
        val searchIcon = ImageView(this).apply {
            setImageResource(android.R.drawable.ic_menu_search)
            setColorFilter(Color.LTGRAY)
        }

        searchBox.addView(
            searchIcon,
            LinearLayout.LayoutParams(dp(24), dp(24))
        )

        // Ô nhập tên phim
        val q = EditText(this).apply {
            hint = "Tên phim hoặc thể loại..."
            textSize = 15f
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            setSingleLine(true)
            background = null
            setPadding(dp(12), 0, 0, 0)

            imeOptions =
                android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH
        }

        searchBox.addView(
            q,
            LinearLayout.LayoutParams(0, -1, 1f)
        )

        // Nút tìm kiếm
        val searchButton = TextView(this).apply {
            text = "Tìm kiếm"
            textSize = 15f
            setTextColor(Color.WHITE)

            setTypeface(
                null,
                android.graphics.Typeface.BOLD
            )

            gravity = android.view.Gravity.CENTER

            background =
                android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.rgb(229, 9, 20))
                    cornerRadius = dp(10).toFloat()
                }
        }

        body.addView(
            searchButton,
            LinearLayout.LayoutParams(-1, dp(46)).apply {
                bottomMargin = dp(20)
            }
        )

        // Tiêu đề danh sách phim
        val heading = TextView(this).apply {
            text = "Khám phá phim"
            textSize = 20f
            setTextColor(Color.WHITE)

            setTypeface(
                null,
                android.graphics.Typeface.BOLD
            )

            setPadding(0, 0, 0, dp(10))
        }

        body.addView(heading)

        val fixedCount = body.childCount

        // Xử lý tìm kiếm
        fun performSearch() {

            val value = q.text.toString().trim()

            val keyboard = getSystemService(
                android.content.Context.INPUT_METHOD_SERVICE
            ) as android.view.inputmethod.InputMethodManager

            keyboard.hideSoftInputFromWindow(
                q.windowToken, 0
            )

            q.clearFocus()

            generation++

            if (body.childCount > fixedCount) {
                body.removeViews(
                    fixedCount,
                    body.childCount - fixedCount
                )
            }

            heading.text = if (value.isEmpty()) {
                "Khám phá phim"
            } else {
                "Kết quả: $value"
            }

            loadMovies(value)
        }

        searchButton.setOnClickListener {
            performSearch()
        }

        q.setOnEditorActionListener { _, actionId, _ ->

            if (actionId ==
                android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH
            ) {
                performSearch()
                true
            } else {
                false
            }
        }

        loadMovies("")
    }

    private fun loadMovies(q: String) {
        val g = generation; db.collection("movies").get().addOnSuccessListener {
            if (g != generation) return@addOnSuccessListener;
            val movies = it.documents.filter { d ->
                (d.getString("title").orEmpty() + " " + d.getString("category").orEmpty()).contains(
                    q,
                    true
                )
            }; if (movies.isEmpty()) {
            val emptyMessage = TextView(this).apply {
                text = "Không tìm thấy phim phù hợp.\nHãy thử từ khóa khác."
                textSize = 15f
                setTextColor(Color.GRAY)
                gravity = android.view.Gravity.CENTER
                setPadding(dp(10), dp(40), dp(10), dp(40))
            }

            body.addView(
                emptyMessage,
                LinearLayout.LayoutParams(-1, -2)
            )
        }; movies.sortedByDescending {
            it.getBoolean("featured") == true
        }.chunked(2).forEach { items ->

            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
            }

            body.addView(
                row,
                LinearLayout.LayoutParams(-1, -2)
            )

            items.forEach { movie ->
                movieCard(movie, row)
            }

            if (items.size == 1) {
                row.addView(
                    android.view.View(this),
                    LinearLayout.LayoutParams(0, 1, 1f)
                )
            }
        }
        }.addOnFailureListener { fail(it) }
    }

    private fun movieCard(
        d: DocumentSnapshot,
        parent: LinearLayout = body
    ) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(4), dp(4), dp(4), dp(10))

            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.rgb(22, 22, 22))
                cornerRadius = dp(12).toFloat()
            }

            setOnClickListener { detail(d) }
        }

        parent.addView(
            card,
            LinearLayout.LayoutParams(0, -2, 1f).apply {
                setMargins(dp(5), dp(5), dp(5), dp(10))
            }
        )

        val img = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP

            background =
                android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.rgb(25, 25, 25))
                    cornerRadius = dp(10).toFloat()
                }

            clipToOutline = true
        }

        card.addView(
            img,
            LinearLayout.LayoutParams(-1, dp(100))
        )

        Glide.with(this)
            .load(d.getString("posterUrl"))
            .centerCrop()
            .into(img)

        val title = TextView(this).apply {
            text = d.getString("title").orEmpty()
            textSize = 16f
            setTextColor(Color.WHITE)
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, dp(10), 0, dp(4))
            maxLines = 2
            minLines = 2
        }

        card.addView(title)

        val category = TextView(this).apply {
            text = d.getString("category").orEmpty()
            textSize = 12f
            setTextColor(Color.LTGRAY)
        }

        card.addView(category)
    }

    private fun detail(d: DocumentSnapshot) {
        screen("CINEFLIX")

        val red = Color.rgb(229, 9, 20)
        val isSeries = d.getBoolean("series") == true

        // Hàm tạo nút bấm
        fun actionButton(
            label: String,
            bgColor: Int,
            parent: LinearLayout = body,
            weight: Float = 0f,
            action: () -> Unit
        ) {
            val btn = TextView(this).apply {
                text = label
                textSize = 15f
                setTextColor(Color.WHITE)

                gravity = android.view.Gravity.CENTER

                setTypeface(
                    null,
                    android.graphics.Typeface.BOLD
                )

                background =
                    android.graphics.drawable.GradientDrawable().apply {
                        setColor(bgColor)
                        cornerRadius = dp(10).toFloat()
                    }

                setOnClickListener { action() }
            }

            parent.addView(
                btn,
                LinearLayout.LayoutParams(
                    if (weight > 0f) 0 else -1,
                    dp(48),
                    weight
                ).apply {
                    setMargins(dp(3), dp(6), dp(3), dp(6))
                }
            )
        }

        // Nút quay lại
        val back = TextView(this).apply {
            text = "‹  Quay lại"
            textSize = 16f
            setTextColor(Color.LTGRAY)
            setPadding(0, dp(8), 0, dp(12))
            setOnClickListener { home() }
        }

        body.addView(back)

        // Poster phim
        val img = ImageView(this).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER

            background =
                android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.rgb(15, 15, 15))
                    cornerRadius = dp(12).toFloat()
                }

            clipToOutline = true
        }

        body.addView(
            img,
            LinearLayout.LayoutParams(-1, dp(220))
        )

        Glide.with(this)
            .load(d.getString("posterUrl"))
            .fitCenter()
            .into(img)

        // Tên phim
        val movieTitle = TextView(this).apply {
            text = d.getString("title").orEmpty()
            textSize = 28f
            setTextColor(Color.WHITE)

            setTypeface(
                null,
                android.graphics.Typeface.BOLD
            )

            setPadding(0, dp(16), 0, dp(8))
        }

        body.addView(movieTitle)

        // Thể loại và loại phim
        val category = TextView(this).apply {
            text = d.getString("category").orEmpty() +
                    if (isSeries) "  •  Phim bộ"
                    else "  •  Phim lẻ"

            textSize = 14f
            setTextColor(Color.LTGRAY)
            setPadding(0, 0, 0, dp(12))
        }

        body.addView(category)

        // Nút phát phim lẻ
        if (!isSeries) {
            actionButton("▶  Phát / Tiếp tục xem", red) {
                play(
                    d.id,
                    d.getString("videoUrl").orEmpty(),
                    ""
                )
            }
        }

        // Firebase yêu thích
        val ref = db.collection("users")
            .document(uid)
            .collection("favorites")
            .document(d.id)

        // Hai nút yêu thích nằm ngang
        val favoriteRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        body.addView(
            favoriteRow,
            LinearLayout.LayoutParams(-1, -2)
        )

        actionButton(
            "♡  Thêm yêu thích",
            Color.rgb(35, 35, 35),
            favoriteRow,
            1f
        ) {
            ref.set(mapOf("movieId" to d.id))
                .addOnSuccessListener {
                    toast("Đã thêm")
                }
                .addOnFailureListener {
                    fail(it)
                }
        }

        actionButton(
            "−  Bỏ yêu thích",
            Color.rgb(35, 35, 35),
            favoriteRow,
            1f
        ) {
            ref.delete()
                .addOnSuccessListener {
                    toast("Đã xóa")
                }
                .addOnFailureListener {
                    fail(it)
                }
        }

        // Đường phân cách
        val divider = android.view.View(this).apply {
            setBackgroundColor(Color.rgb(45, 45, 45))
        }

        body.addView(
            divider,
            LinearLayout.LayoutParams(-1, dp(1)).apply {
                topMargin = dp(16)
                bottomMargin = dp(16)
            }
        )

        // Tiêu đề nội dung phim
        val descriptionTitle = TextView(this).apply {
            text = "Nội dung phim"
            textSize = 20f
            setTextColor(Color.WHITE)

            setTypeface(
                null,
                android.graphics.Typeface.BOLD
            )
        }

        body.addView(descriptionTitle)

        // Mô tả phim
        val description = TextView(this).apply {
            text = d.getString("description").orEmpty()
            textSize = 15f
            setTextColor(Color.rgb(190, 190, 190))
            setLineSpacing(dp(4).toFloat(), 1f)
            setPadding(0, dp(10), 0, dp(20))
        }

        body.addView(description)

        // Danh sách tập phim
        if (isSeries) {

            val episodeTitle = TextView(this).apply {
                text = "Danh sách tập phim"
                textSize = 20f
                setTextColor(Color.WHITE)

                setTypeface(
                    null,
                    android.graphics.Typeface.BOLD
                )

                setPadding(0, dp(8), 0, dp(10))
            }

            body.addView(episodeTitle)

            val g = generation

            d.reference.collection("episodes")
                .orderBy("number")
                .get()
                .addOnSuccessListener {
                    if (g == generation) {
                        it.documents.forEach { ep ->

                            actionButton(
                                "▶  Tập ${ep.getLong("number")}: " +
                                        ep.getString("title").orEmpty(),
                                Color.rgb(35, 35, 35)
                            ) {
                                play(
                                    d.id,
                                    ep.getString("videoUrl").orEmpty(),
                                    ep.id
                                )
                            }
                        }
                    }
                }
                .addOnFailureListener {
                    fail(it)
                }
        }
    }

    private fun play(id: String, url: String, episode: String) {
        if (!url.startsWith("https://")) {
            toast("URL video HTTPS không hợp lệ"); return
        }; startActivity(
            Intent(this, PlayerActivity::class.java).putExtra("movie", id).putExtra("url", url)
                .putExtra("episode", episode)
        )
    }

    private fun saved(kind: String) {

        val isFavorite = kind == "favorites"

        screen(
            if (isFavorite) "Yêu thích"
            else "Lịch sử xem"
        )

        val g = generation

        // Dòng mô tả
        val subtitle = TextView(this).apply {
            text = if (isFavorite) {
                "Bộ sưu tập phim yêu thích của bạn"
            } else {
                "Những bộ phim bạn đã xem"
            }

            textSize = 14f
            setTextColor(Color.LTGRAY)
            setPadding(0, dp(4), 0, dp(16))
        }

        body.addView(subtitle)

        // Đường phân cách
        val line = android.view.View(this).apply {
            setBackgroundColor(Color.rgb(40, 40, 40))
        }

        body.addView(
            line,
            LinearLayout.LayoutParams(-1, dp(1))
        )

        // Giao diện khi danh sách trống
        fun showEmpty() {

            val emptyBox = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = android.view.Gravity.CENTER
                setPadding(dp(20), dp(50), dp(20), dp(30))
            }

            body.addView(
                emptyBox,
                LinearLayout.LayoutParams(-1, -2)
            )

            // Biểu tượng
            val icon = TextView(this).apply {

                text = if (isFavorite) "♡" else "◷"

                textSize = 42f
                setTextColor(Color.rgb(229, 9, 20))
                gravity = android.view.Gravity.CENTER

                background =
                    android.graphics.drawable.GradientDrawable().apply {
                        setColor(Color.rgb(48, 22, 25))
                        cornerRadius = dp(50).toFloat()
                    }
            }

            emptyBox.addView(
                icon,
                LinearLayout.LayoutParams(dp(86), dp(86))
            )

            // Tiêu đề
            val emptyTitle = TextView(this).apply {

                text = if (isFavorite) {
                    "Chưa có phim yêu thích"
                } else {
                    "Chưa có lịch sử xem"
                }

                textSize = 20f
                setTextColor(Color.WHITE)

                setTypeface(
                    null,
                    android.graphics.Typeface.BOLD
                )

                gravity = android.view.Gravity.CENTER
                setPadding(0, dp(20), 0, dp(10))
            }

            emptyBox.addView(emptyTitle)

            // Nội dung mô tả
            val message = TextView(this).apply {

                text = if (isFavorite) {
                    "Lưu những bộ phim bạn yêu thích để xem lại bất cứ lúc nào."
                } else {
                    "Những bộ phim bạn đã xem sẽ xuất hiện tại đây."
                }

                textSize = 14f
                setTextColor(Color.GRAY)
                gravity = android.view.Gravity.CENTER
                setPadding(0, 0, 0, dp(24))
            }

            emptyBox.addView(message)

            // Nút khám phá phim
            val exploreButton = TextView(this).apply {

                text = "Khám phá phim ngay"
                textSize = 15f
                setTextColor(Color.WHITE)

                setTypeface(
                    null,
                    android.graphics.Typeface.BOLD
                )

                gravity = android.view.Gravity.CENTER

                background =
                    android.graphics.drawable.GradientDrawable().apply {
                        setColor(Color.rgb(229, 9, 20))
                        cornerRadius = dp(10).toFloat()
                    }

                setOnClickListener {
                    home()
                }
            }

            emptyBox.addView(
                exploreButton,
                LinearLayout.LayoutParams(-1, dp(46))
            )
        }

        // Lấy danh sách phim từ Firebase
        db.collection("users")
            .document(uid)
            .collection(kind)
            .get()
            .addOnSuccessListener { result ->

                if (g != generation) {
                    return@addOnSuccessListener
                }

                val ids = result.documents.mapNotNull {
                    it.getString("movieId")
                }.distinct()

                if (ids.isEmpty()) {
                    showEmpty()
                    return@addOnSuccessListener
                }

                val tasks = ids.map { id ->
                    db.collection("movies")
                        .document(id)
                        .get()
                }

                com.google.android.gms.tasks.Tasks
                    .whenAllSuccess<DocumentSnapshot>(tasks)
                    .addOnSuccessListener { documents ->

                        if (g == generation) {

                            val movies = documents.filter {
                                it.exists()
                            }

                            if (movies.isEmpty()) {
                                showEmpty()
                            } else {

                                // Số lượng phim
                                val count = TextView(this).apply {
                                    text = "${movies.size} bộ phim"
                                    textSize = 14f
                                    setTextColor(Color.LTGRAY)
                                    setPadding(0, dp(16), 0, dp(8))
                                }

                                body.addView(count)

                                // Hiển thị phim theo hai cột
                                movies.chunked(2).forEach { items ->

                                    val row = LinearLayout(this).apply {
                                        orientation =
                                            LinearLayout.HORIZONTAL
                                    }

                                    body.addView(
                                        row,
                                        LinearLayout.LayoutParams(-1, -2)
                                    )

                                    items.forEach { movie ->
                                        movieCard(movie, row)
                                    }

                                    if (items.size == 1) {
                                        row.addView(
                                            android.view.View(this),
                                            LinearLayout.LayoutParams(
                                                0, 1, 1f
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                    .addOnFailureListener {
                        if (g == generation) fail(it)
                    }
            }
            .addOnFailureListener {
                if (g == generation) fail(it)
            }
    }

    private fun profile() {
        screen("Cá nhân")

        val red = Color.rgb(229, 9, 20)
        val profileGeneration = generation

        fun rounded(
            color: Int,
            radius: Int = 12,
            stroke: Int? = null
        ): android.graphics.drawable.GradientDrawable {
            return android.graphics.drawable.GradientDrawable().apply {
                setColor(color)
                cornerRadius = dp(radius).toFloat()

                if (stroke != null) {
                    setStroke(dp(1), stroke)
                }
            }
        }

        // Khu vực thông tin người dùng
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = android.view.Gravity.CENTER
            setPadding(0, dp(20), 0, dp(24))
        }

        body.addView(header)

        // Avatar
        val avatar = ImageView(this).apply {
            setImageResource(R.drawable.avatar)

            scaleType = ImageView.ScaleType.CENTER_CROP

            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.OVAL
                setColor(Color.rgb(48, 25, 28))
            }

            clipToOutline = true
        }

        header.addView(
            avatar,
            LinearLayout.LayoutParams(dp(90), dp(90))
        )

        // Tên người dùng
        val displayName = TextView(this).apply {
            text = "Người dùng CineFlix"
            textSize = 22f
            setTextColor(Color.WHITE)
            setTypeface(null, android.graphics.Typeface.BOLD)
            gravity = android.view.Gravity.CENTER
            setPadding(0, dp(12), 0, dp(5))
        }

        header.addView(displayName)

        // Email
        val email = TextView(this).apply {
            text = auth.currentUser?.email.orEmpty()
            textSize = 14f
            setTextColor(Color.LTGRAY)
            gravity = android.view.Gravity.CENTER
        }

        header.addView(email)

        // Vai trò tài khoản
        val role = TextView(this).apply {
            text = if (admin)
                "Quản trị viên CineFlix"
            else
                "Thành viên CineFlix"

            textSize = 12f
            setTextColor(red)
            gravity = android.view.Gravity.CENTER
            setPadding(0, dp(8), 0, 0)
        }

        header.addView(role)

        // Tiêu đề thông tin tài khoản
        val section = TextView(this).apply {
            text = "Thông tin tài khoản"
            textSize = 18f
            setTextColor(Color.WHITE)
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, dp(8), 0, dp(12))
        }

        body.addView(section)

        val label = TextView(this).apply {
            text = "Tên hiển thị"
            textSize = 13f
            setTextColor(Color.LTGRAY)
            setPadding(0, 0, 0, dp(8))
        }

        body.addView(label)

        // Ô nhập tên
        val name = EditText(this).apply {
            hint = "Nhập tên hiển thị"
            textSize = 15f
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            setSingleLine(true)
            setPadding(dp(15), 0, dp(15), 0)

            background = rounded(
                Color.rgb(32, 32, 32),
                10,
                Color.rgb(55, 55, 55)
            )
        }

        body.addView(
            name,
            LinearLayout.LayoutParams(-1, dp(52))
        )

        // Hàm tạo nút
        fun profileButton(
            label: String,
            bg: Int,
            fg: Int,
            stroke: Int? = null,
            action: () -> Unit
        ) {
            val btn = TextView(this).apply {
                text = label
                textSize = 15f
                setTextColor(fg)
                gravity = android.view.Gravity.CENTER
                setTypeface(null, android.graphics.Typeface.BOLD)
                background = rounded(bg, 10, stroke)
                setOnClickListener { action() }
            }

            body.addView(
                btn,
                LinearLayout.LayoutParams(-1, dp(48)).apply {
                    topMargin = dp(12)
                }
            )
        }

        // Cập nhật tên và avatar
        fun updateHeader(value: String) {
            displayName.text = value.ifBlank {
                "Người dùng CineFlix"
            }
        }

        // Lấy thông tin từ Firebase
        val userRef = db.collection("users").document(uid)

        userRef.get()
            .addOnSuccessListener {
                if (profileGeneration == generation) {
                    val fullName = it.getString("fullName").orEmpty()

                    name.setText(fullName)
                    updateHeader(fullName)
                }
            }
            .addOnFailureListener {
                if (profileGeneration == generation) {
                    fail(it)
                }
            }

        // Nút lưu thông tin
        profileButton(
            "Lưu thông tin",
            red,
            Color.WHITE
        ) {
            val newName = name.text.toString().trim()

            if (newName.isEmpty()) {
                toast("Vui lòng nhập tên hiển thị")
            } else {
                userRef.update("fullName", newName)
                    .addOnSuccessListener {
                        if (profileGeneration == generation) {
                            updateHeader(newName)
                            toast("Đã lưu thông tin")
                        }
                    }
                    .addOnFailureListener {
                        if (profileGeneration == generation) {
                            fail(it)
                        }
                    }
            }
        }

        // Tiêu đề tiện ích
        val menuTitle = TextView(this).apply {
            text = "Tiện ích"
            textSize = 18f
            setTextColor(Color.WHITE)
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, dp(24), 0, dp(2))
        }

        body.addView(menuTitle)

        // Hàm tạo mục menu
        fun menuItem(label: String, action: () -> Unit) {
            val item = TextView(this).apply {
                text = label
                textSize = 15f
                setTextColor(Color.WHITE)
                gravity = android.view.Gravity.CENTER_VERTICAL
                setPadding(dp(16), 0, dp(16), 0)
                background = rounded(
                    Color.rgb(30, 30, 30),
                    10
                )

                setOnClickListener { action() }
            }

            body.addView(
                item,
                LinearLayout.LayoutParams(-1, dp(50)).apply {
                    topMargin = dp(8)
                }
            )
        }

        menuItem("♡    Phim yêu thích     ›") {
            saved("favorites")
        }

        menuItem("◷    Lịch sử xem          ›") {
            saved("history")
        }

        // Chỉ quản trị viên mới thấy mục này
        if (admin) {
            menuItem("⚙    Quản trị hệ thống     ›") {
                manage()
            }
        }

        // Nút đăng xuất
        profileButton(
            "Đăng xuất",
            Color.TRANSPARENT,
            red,
            red
        ) {
            auth.signOut()
            admin = false
            login()
        }

        // Phiên bản ứng dụng
        val version = TextView(this).apply {
            text = "CineFlix • Version 1.0"
            textSize = 12f
            setTextColor(Color.GRAY)
            gravity = android.view.Gravity.CENTER
            setPadding(0, dp(20), 0, dp(20))
        }

        body.addView(version)
    }

    private fun manage() {
        if (!admin) return

        screen("Quản trị hệ thống")

        val red = Color.rgb(229, 9, 20)
        val dark = Color.rgb(32, 32, 32)

        fun rounded(
            color: Int,
            radius: Int = 12,
            stroke: Int = Color.TRANSPARENT
        ): android.graphics.drawable.GradientDrawable {
            return android.graphics.drawable.GradientDrawable().apply {
                setColor(color)
                cornerRadius = dp(radius).toFloat()

                if (stroke != Color.TRANSPARENT) {
                    setStroke(dp(1), stroke)
                }
            }
        }

        fun adminButton(
            parent: LinearLayout,
            label: String,
            bg: Int,
            fg: Int = Color.WHITE,
            stroke: Int = Color.TRANSPARENT,
            horizontal: Boolean = false,
            action: () -> Unit
        ) {
            val btn = TextView(this).apply {
                text = label
                textSize = 14f
                setTextColor(fg)

                setTypeface(
                    null,
                    android.graphics.Typeface.BOLD
                )

                gravity = android.view.Gravity.CENTER
                background = rounded(bg, 8, stroke)

                setOnClickListener { action() }
            }

            val params = if (horizontal) {
                LinearLayout.LayoutParams(0, dp(42), 1f)
            } else {
                LinearLayout.LayoutParams(-1, dp(48))
            }

            params.setMargins(
                dp(3), dp(6), dp(3), dp(6)
            )

            parent.addView(btn, params)
        }

        // Mô tả trang quản trị
        val subtitle = TextView(this).apply {
            text = "Quản lý nội dung và người dùng CineFlix"
            textSize = 14f
            setTextColor(Color.LTGRAY)
            setPadding(0, 0, 0, dp(16))
        }

        body.addView(subtitle)

        // Khu vực thống kê
        val stats = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        body.addView(
            stats,
            LinearLayout.LayoutParams(-1, -2)
        )

        fun statCard(number: Int, label: String) {
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = android.view.Gravity.CENTER
                background = rounded(dark)
                setPadding(dp(4), dp(16), dp(4), dp(16))
            }

            val value = TextView(this).apply {
                text = number.toString()
                textSize = 28f
                setTextColor(red)

                setTypeface(
                    null,
                    android.graphics.Typeface.BOLD
                )
            }

            val caption = TextView(this).apply {
                text = label
                textSize = 12f
                setTextColor(Color.LTGRAY)
                gravity = android.view.Gravity.CENTER
            }

            card.addView(value)
            card.addView(caption)

            stats.addView(
                card,
                LinearLayout.LayoutParams(0, -2, 1f).apply {
                    setMargins(dp(3), 0, dp(3), dp(12))
                }
            )
        }

        // Nút thêm phim
        adminButton(
            body,
            "+ Thêm phim mới",
            red
        ) {
            edit(null)
        }

        // Nút quản lý người dùng
        adminButton(
            body,
            "Danh sách người dùng",
            dark
        ) {
            users()
        }

        // Tiêu đề danh sách
        val heading = TextView(this).apply {
            text = "Danh sách phim"
            textSize = 20f
            setTextColor(Color.WHITE)

            setTypeface(
                null,
                android.graphics.Typeface.BOLD
            )

            setPadding(0, dp(20), 0, dp(12))
        }

        body.addView(heading)

        val g = generation

        db.collection("movies").get()
            .addOnSuccessListener { result ->

                if (g != generation) {
                    return@addOnSuccessListener
                }

                val movies = result.documents

                val seriesCount = movies.count {
                    it.getBoolean("series") == true
                }

                val singleCount = movies.size - seriesCount

                statCard(movies.size, "Tổng số phim")
                statCard(singleCount, "Phim lẻ")
                statCard(seriesCount, "Phim bộ")

                if (movies.isEmpty()) {
                    text("Chưa có phim trong hệ thống")
                }

                movies.forEach { d ->

                    val isSeries =
                        d.getBoolean("series") == true

                    val card = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        background = rounded(dark)

                        setPadding(
                            dp(12), dp(12),
                            dp(12), dp(8)
                        )
                    }

                    body.addView(
                        card,
                        LinearLayout.LayoutParams(-1, -2).apply {
                            bottomMargin = dp(12)
                        }
                    )

                    // Hàng poster và thông tin phim
                    val infoRow = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = android.view.Gravity.CENTER_VERTICAL
                    }

                    card.addView(infoRow)

                    val poster = ImageView(this).apply {
                        scaleType = ImageView.ScaleType.CENTER_CROP
                        background = rounded(Color.BLACK, 8)
                        clipToOutline = true
                    }

                    infoRow.addView(
                        poster,
                        LinearLayout.LayoutParams(
                            dp(105), dp(78)
                        )
                    )

                    Glide.with(this)
                        .load(d.getString("posterUrl"))
                        .centerCrop()
                        .into(poster)

                    val info = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(dp(12), 0, 0, 0)
                    }

                    infoRow.addView(
                        info,
                        LinearLayout.LayoutParams(0, -2, 1f)
                    )

                    val title = TextView(this).apply {
                        text = d.getString("title").orEmpty()
                        textSize = 17f
                        setTextColor(Color.WHITE)

                        setTypeface(
                            null,
                            android.graphics.Typeface.BOLD
                        )
                    }

                    val category = TextView(this).apply {
                        val type = if (isSeries) {
                            "Phim bộ"
                        } else {
                            "Phim lẻ"
                        }

                        text = "${d.getString("category").orEmpty()} • $type"
                        textSize = 12f
                        setTextColor(Color.LTGRAY)
                        setPadding(0, dp(6), 0, 0)
                    }

                    info.addView(title)
                    info.addView(category)

                    // Hàng nút chức năng
                    val actions = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        setPadding(0, dp(8), 0, 0)
                    }

                    card.addView(actions)

                    // Sửa phim
                    adminButton(
                        actions,
                        "Sửa phim",
                        Color.rgb(55, 55, 55),
                        horizontal = true
                    ) {
                        edit(d)
                    }

                    // Quản lý tập phim
                    if (isSeries) {
                        adminButton(
                            actions,
                            "Quản lý tập",
                            Color.rgb(55, 55, 55),
                            horizontal = true
                        ) {
                            episodes(d)
                        }
                    }

                    // Xóa phim
                    adminButton(
                        actions,
                        "Xóa phim",
                        Color.TRANSPARENT,
                        red,
                        red,
                        true
                    ) {
                        AlertDialog.Builder(this)
                            .setTitle("Xóa phim")
                            .setMessage(
                                "Bạn có chắc muốn xóa phim này? " +
                                        "Hãy xóa các tập phim trước."
                            )
                            .setNegativeButton("Hủy", null)
                            .setPositiveButton("Xóa") { _, _ ->

                                d.reference
                                    .collection("episodes")
                                    .limit(1)
                                    .get()
                                    .addOnSuccessListener { r ->

                                        if (!r.isEmpty) {
                                            toast("Cần xóa hết tập trước")
                                        } else {
                                            d.reference.delete()
                                                .addOnSuccessListener {
                                                    toast("Đã xóa phim")

                                                    if (g == generation) {
                                                        manage()
                                                    }
                                                }
                                                .addOnFailureListener {
                                                    fail(it)
                                                }
                                        }
                                    }
                                    .addOnFailureListener {
                                        fail(it)
                                    }
                            }
                            .show()
                    }
                }
            }
            .addOnFailureListener {
                if (g == generation) {
                    fail(it)
                }
            }
    }

    private fun edit(d: DocumentSnapshot?) {
        if (!admin) return

        screen(
            if (d == null) "Thêm phim mới"
            else "Sửa thông tin phim"
        )

        val red = Color.rgb(229, 9, 20)
        val dark = Color.rgb(32, 32, 32)

        fun rounded(
            color: Int,
            radius: Int = 10,
            stroke: Int = Color.TRANSPARENT
        ): android.graphics.drawable.GradientDrawable {
            return android.graphics.drawable.GradientDrawable().apply {
                setColor(color)
                cornerRadius = dp(radius).toFloat()

                if (stroke != Color.TRANSPARENT) {
                    setStroke(dp(1), stroke)
                }
            }
        }

        // Nút quay lại
        val back = TextView(this).apply {
            text = "‹  Quay lại quản trị"
            textSize = 16f
            setTextColor(Color.LTGRAY)
            setPadding(0, dp(8), 0, dp(16))

            setOnClickListener {
                manage()
            }
        }

        body.addView(back)

        // Khu vực xem trước poster
        val previewBox = android.widget.FrameLayout(this).apply {
            background = rounded(dark, 12)
            clipToOutline = true
        }

        body.addView(
            previewBox,
            LinearLayout.LayoutParams(-1, dp(180)).apply {
                bottomMargin = dp(16)
            }
        )

        val placeholder = TextView(this).apply {
            text = "▧\nẢnh poster phim"
            textSize = 16f
            setTextColor(Color.GRAY)
            gravity = android.view.Gravity.CENTER
        }

        previewBox.addView(
            placeholder,
            android.widget.FrameLayout.LayoutParams(-1, -1)
        )

        val preview = ImageView(this).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
        }

        previewBox.addView(
            preview,
            android.widget.FrameLayout.LayoutParams(-1, -1)
        )

        fun loadPoster(url: String) {
            Glide.with(this).clear(preview)

            if (url.startsWith("https://")) {
                Glide.with(this)
                    .load(url)
                    .fitCenter()
                    .into(preview)
            }
        }

        loadPoster(
            d?.getString("posterUrl").orEmpty()
        )

        // Tiêu đề từng khu vực
        fun section(label: String) {
            val heading = TextView(this).apply {
                text = label
                textSize = 19f
                setTextColor(Color.WHITE)

                setTypeface(
                    null,
                    android.graphics.Typeface.BOLD
                )

                setPadding(0, dp(16), 0, dp(12))
            }

            body.addView(heading)
        }

        // Tạo ô nhập liệu
        fun inputField(
            label: String,
            hintValue: String,
            value: String,
            multiline: Boolean = false
        ): EditText {

            val caption = TextView(this).apply {
                text = label
                textSize = 14f
                setTextColor(Color.LTGRAY)
                setPadding(0, dp(4), 0, dp(6))
            }

            body.addView(caption)

            val input = EditText(this).apply {
                hint = hintValue
                setText(value)
                textSize = 15f
                setTextColor(Color.WHITE)
                setHintTextColor(Color.GRAY)

                background = rounded(
                    dark,
                    10,
                    Color.rgb(55, 55, 55)
                )

                setPadding(
                    dp(14), dp(12),
                    dp(14), dp(12)
                )

                if (multiline) {
                    inputType =
                        android.text.InputType.TYPE_CLASS_TEXT or
                                android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE

                    minLines = 4
                    gravity = android.view.Gravity.TOP
                } else {
                    setSingleLine(true)
                }
            }

            body.addView(
                input,
                LinearLayout.LayoutParams(
                    -1,
                    if (multiline) dp(120) else dp(52)
                ).apply {
                    bottomMargin = dp(12)
                }
            )

            return input
        }

        section("Thông tin phim")

        val fields = linkedMapOf(
            "title" to inputField(
                "Tên phim",
                "Nhập tên phim",
                d?.getString("title").orEmpty()
            ),

            "description" to inputField(
                "Mô tả",
                "Nhập nội dung phim",
                d?.getString("description").orEmpty(),
                true
            ),

            "category" to inputField(
                "Thể loại",
                "Ví dụ: Hoạt hình, Hành động",
                d?.getString("category").orEmpty()
            ),

            "posterUrl" to inputField(
                "URL poster",
                "https://...",
                d?.getString("posterUrl").orEmpty()
            ),

            "videoUrl" to inputField(
                "URL video",
                "https://...",
                d?.getString("videoUrl").orEmpty()
            )
        )

        // Cập nhật poster khi nhập URL
        fields["posterUrl"]?.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                loadPoster(
                    fields["posterUrl"]
                        ?.text.toString().trim()
                )
            }
        }

        // Nút chức năng
        fun formButton(
            label: String,
            bg: Int,
            fg: Int = Color.WHITE,
            stroke: Int = Color.TRANSPARENT,
            action: () -> Unit
        ): TextView {

            val btn = TextView(this).apply {
                text = label
                textSize = 15f
                setTextColor(fg)

                setTypeface(
                    null,
                    android.graphics.Typeface.BOLD
                )

                gravity = android.view.Gravity.CENTER
                background = rounded(bg, 10, stroke)

                setOnClickListener {
                    action()
                }
            }

            body.addView(
                btn,
                LinearLayout.LayoutParams(-1, dp(50)).apply {
                    topMargin = dp(8)
                    bottomMargin = dp(4)
                }
            )

            return btn
        }

        formButton(
            "Xem trước poster",
            dark
        ) {
            loadPoster(
                fields["posterUrl"]?.text.toString().trim()
            )
        }

        section("Tùy chọn phim")

        // Công tắc tùy chọn
        fun option(
            label: String,
            checked: Boolean
        ): android.widget.Switch {

            val toggle = android.widget.Switch(this).apply {
                text = label
                textSize = 16f
                setTextColor(Color.WHITE)
                isChecked = checked

                background = rounded(dark, 10)

                setPadding(
                    dp(14), dp(12),
                    dp(14), dp(12)
                )

                thumbTintList =
                    android.content.res.ColorStateList(
                        arrayOf(
                            intArrayOf(android.R.attr.state_checked),
                            intArrayOf()
                        ),
                        intArrayOf(red, Color.LTGRAY)
                    )

                trackTintList =
                    android.content.res.ColorStateList(
                        arrayOf(
                            intArrayOf(android.R.attr.state_checked),
                            intArrayOf()
                        ),
                        intArrayOf(
                            Color.rgb(120, 15, 20),
                            Color.DKGRAY
                        )
                    )
            }

            body.addView(
                toggle,
                LinearLayout.LayoutParams(-1, dp(56)).apply {
                    bottomMargin = dp(8)
                }
            )

            return toggle
        }

        val series = option(
            "Phim bộ",
            d?.getBoolean("series") == true
        )

        val featured = option(
            "Phim nổi bật",
            d?.getBoolean("featured") == true
        )

        // Nút lưu phim
        var saving = false
        val g = generation

        formButton(
            "Lưu phim",
            red
        ) save@{

            if (saving) return@save

            val data = mutableMapOf<String, Any>()

            fields.forEach { (k, v) ->
                data[k] = v.text.toString().trim()
            }

            if (data["title"].toString().isBlank()) {
                toast("Vui lòng nhập tên phim")
                fields["title"]?.requestFocus()
                return@save
            }

            data["series"] = series.isChecked
            data["featured"] = featured.isChecked

            val ref = d?.reference
                ?: db.collection("movies").document()

            saving = true

            ref.set(
                data,
                com.google.firebase.firestore.SetOptions.merge()
            )
                .addOnSuccessListener {
                    saving = false

                    if (g == generation) {
                        toast(
                            if (d == null) "Đã thêm phim mới"
                            else "Đã cập nhật phim"
                        )

                        manage()
                    }
                }
                .addOnFailureListener {
                    saving = false

                    if (g == generation) {
                        fail(it)
                    }
                }
        }

        // Nút hủy
        formButton(
            "Hủy bỏ",
            Color.TRANSPARENT,
            Color.LTGRAY,
            Color.DKGRAY
        ) {
            manage()
        }
    }

    private fun episodes(d: DocumentSnapshot) {
        if (!admin) return

        screen("Quản lý tập phim")

        val red = Color.rgb(229, 9, 20)
        val dark = Color.rgb(32, 32, 32)

        fun rounded(
            color: Int,
            radius: Int = 12,
            stroke: Int? = null
        ): android.graphics.drawable.GradientDrawable {
            return android.graphics.drawable.GradientDrawable().apply {
                setColor(color)
                cornerRadius = dp(radius).toFloat()

                if (stroke != null) {
                    setStroke(dp(1), stroke)
                }
            }
        }

        fun label(
            value: String,
            size: Float,
            color: Int = Color.WHITE,
            bold: Boolean = false
        ): TextView {
            return TextView(this).apply {
                text = value
                textSize = size
                setTextColor(color)

                if (bold) {
                    setTypeface(
                        null,
                        android.graphics.Typeface.BOLD
                    )
                }
            }
        }

        fun actionButton(
            parent: LinearLayout,
            value: String,
            bg: Int,
            fg: Int = Color.WHITE,
            stroke: Int? = null,
            weight: Float = 0f,
            action: () -> Unit
        ) {
            val btn = label(value, 14f, fg, true).apply {
                gravity = android.view.Gravity.CENTER
                background = rounded(bg, 10, stroke)
                setOnClickListener { action() }
            }

            val params = if (weight > 0f) {
                LinearLayout.LayoutParams(0, dp(44), weight)
            } else {
                LinearLayout.LayoutParams(-1, dp(48))
            }

            params.setMargins(dp(3), dp(6), dp(3), dp(6))
            parent.addView(btn, params)
        }

        // Nút quay lại
        val back = label("‹  Quay lại quản trị", 15f, Color.LTGRAY)
        back.setPadding(0, dp(8), 0, dp(16))
        back.setOnClickListener { manage() }
        body.addView(back)

        // Thông tin phim bộ
        val movieInfo = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            background = rounded(dark)
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }

        body.addView(
            movieInfo,
            LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(16)
            }
        )

        // Poster phim
        val poster = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = rounded(Color.DKGRAY, 8)
            clipToOutline = true
        }

        movieInfo.addView(
            poster,
            LinearLayout.LayoutParams(dp(100), dp(80))
        )

        Glide.with(this)
            .load(d.getString("posterUrl"))
            .into(poster)

        val info = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, 0, 0)
        }

        movieInfo.addView(
            info,
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        info.addView(
            label(
                d.getString("title").orEmpty(),
                17f,
                Color.WHITE,
                true
            )
        )

        info.addView(
            label(
                "${d.getString("category").orEmpty()} • Phim bộ",
                12f,
                Color.LTGRAY
            ).apply {
                setPadding(0, dp(6), 0, dp(6))
            }
        )

        val count = label("Đang tải...", 13f, red, true)
        info.addView(count)

        // Nút thêm tập phim
        actionButton(
            body,
            "+ Thêm tập phim mới",
            red
        ) {
            editEpisode(d, null)
        }

        // Tiêu đề danh sách
        body.addView(
            label(
                "Danh sách tập phim",
                20f,
                Color.WHITE,
                true
            ).apply {
                setPadding(0, dp(20), 0, dp(12))
            }
        )

        val g = generation

        d.reference.collection("episodes")
            .orderBy("number")
            .get()
            .addOnSuccessListener { result ->

                if (g != generation) {
                    return@addOnSuccessListener
                }

                count.text = "${result.size()} tập phim"

                // Trường hợp chưa có tập phim
                if (result.isEmpty) {
                    body.addView(
                        label(
                            "Chưa có tập phim nào.\nHãy thêm tập phim mới.",
                            14f,
                            Color.GRAY
                        ).apply {
                            gravity = android.view.Gravity.CENTER
                            setPadding(0, dp(35), 0, dp(35))
                        }
                    )
                }

                result.documents.forEach { ep ->

                    val number = ep.getLong("number") ?: 0L
                    val title = ep.getString("title").orEmpty()

                    // Card tập phim
                    val card = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        background = rounded(dark)
                        setPadding(
                            dp(12),
                            dp(12),
                            dp(12),
                            dp(10)
                        )
                    }

                    body.addView(
                        card,
                        LinearLayout.LayoutParams(-1, -2).apply {
                            bottomMargin = dp(12)
                        }
                    )

                    val row = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = android.view.Gravity.CENTER_VERTICAL
                    }

                    card.addView(row)

                    // Biểu tượng phát phim
                    val playIcon = label(
                        "▶",
                        24f,
                        red,
                        true
                    ).apply {
                        gravity = android.view.Gravity.CENTER
                        background = rounded(
                            Color.rgb(48, 25, 28),
                            10
                        )
                    }

                    row.addView(
                        playIcon,
                        LinearLayout.LayoutParams(dp(58), dp(58))
                    )

                    // Thông tin tập phim
                    val episodeInfo = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(dp(12), 0, 0, 0)
                    }

                    row.addView(
                        episodeInfo,
                        LinearLayout.LayoutParams(0, -2, 1f)
                    )

                    episodeInfo.addView(
                        label("Tập $number", 17f, Color.WHITE, true)
                    )

                    episodeInfo.addView(
                        label(
                            title.ifBlank { "Tập phim $number" },
                            13f,
                            Color.LTGRAY
                        ).apply {
                            setPadding(0, dp(5), 0, 0)
                        }
                    )

                    // Hàng nút chức năng
                    val actions = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        setPadding(0, dp(8), 0, 0)
                    }

                    card.addView(actions)

                    // Nút sửa tập
                    actionButton(
                        actions,
                        "Sửa tập",
                        Color.rgb(55, 55, 55),
                        weight = 1f
                    ) {
                        editEpisode(d, ep)
                    }

                    // Nút xóa tập
                    actionButton(
                        actions,
                        "Xóa tập",
                        Color.TRANSPARENT,
                        red,
                        red,
                        1f
                    ) {
                        AlertDialog.Builder(this)
                            .setTitle("Xóa tập phim")
                            .setMessage(
                                "Bạn có chắc muốn xóa tập $number không?"
                            )
                            .setNegativeButton("Hủy", null)
                            .setPositiveButton("Xóa") { _, _ ->

                                ep.reference.delete()
                                    .addOnSuccessListener {
                                        toast("Đã xóa tập phim")

                                        if (g == generation) {
                                            episodes(d)
                                        }
                                    }
                                    .addOnFailureListener {
                                        fail(it)
                                    }
                            }
                            .show()
                    }
                }
            }
            .addOnFailureListener {
                if (g == generation) {
                    fail(it)
                }
            }
    }

    private fun editEpisode(
        d: DocumentSnapshot,
        ep: DocumentSnapshot?
    ) {
        if (!admin) return

        screen(
            if (ep == null) "Thêm tập phim mới"
            else "Chỉnh sửa tập phim"
        )

        val red = Color.rgb(229, 9, 20)
        val dark = Color.rgb(32, 32, 32)

        fun rounded(
            color: Int,
            radius: Int = 12,
            stroke: Int? = null
        ): android.graphics.drawable.GradientDrawable {
            return android.graphics.drawable.GradientDrawable().apply {
                setColor(color)
                cornerRadius = dp(radius).toFloat()

                if (stroke != null) {
                    setStroke(dp(1), stroke)
                }
            }
        }

        fun label(
            value: String,
            size: Float,
            color: Int = Color.WHITE,
            bold: Boolean = false
        ): TextView {
            return TextView(this).apply {
                text = value
                textSize = size
                setTextColor(color)

                if (bold) {
                    setTypeface(
                        null,
                        android.graphics.Typeface.BOLD
                    )
                }
            }
        }

        // Nút quay lại
        val back = label(
            "‹  Quay lại quản lý tập phim",
            15f,
            Color.LTGRAY
        ).apply {
            setPadding(0, dp(8), 0, dp(16))
            setOnClickListener { episodes(d) }
        }

        body.addView(back)

        // Thông tin phim bộ
        val movieCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            background = rounded(dark)
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }

        body.addView(
            movieCard,
            LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(20)
            }
        )

        val poster = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = rounded(Color.DKGRAY, 8)
            clipToOutline = true
        }

        movieCard.addView(
            poster,
            LinearLayout.LayoutParams(dp(100), dp(80))
        )

        Glide.with(this)
            .load(d.getString("posterUrl"))
            .into(poster)

        val movieInfo = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, 0, 0)
        }

        movieCard.addView(
            movieInfo,
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        movieInfo.addView(
            label(
                d.getString("title").orEmpty(),
                17f,
                Color.WHITE,
                true
            )
        )

        movieInfo.addView(
            label(
                "${d.getString("category").orEmpty()} • Phim bộ",
                12f,
                Color.LTGRAY
            ).apply {
                setPadding(0, dp(6), 0, 0)
            }
        )

        // Tiêu đề thông tin tập
        body.addView(
            label(
                "Thông tin tập phim",
                20f,
                Color.WHITE,
                true
            ).apply {
                setPadding(0, dp(8), 0, dp(16))
            }
        )

        // Hàm tạo ô nhập liệu
        fun inputField(
            title: String,
            placeholder: String,
            value: String,
            type: Int
        ): android.widget.EditText {

            body.addView(
                label(title, 14f, Color.LTGRAY).apply {
                    setPadding(0, 0, 0, dp(8))
                }
            )

            val input = android.widget.EditText(this).apply {
                hint = placeholder
                setText(value)
                textSize = 15f
                setTextColor(Color.WHITE)
                setHintTextColor(Color.GRAY)
                inputType = type
                setSingleLine(true)

                background = rounded(
                    dark,
                    10,
                    Color.rgb(55, 55, 55)
                )

                setPadding(
                    dp(14),
                    dp(12),
                    dp(14),
                    dp(12)
                )
            }

            body.addView(
                input,
                LinearLayout.LayoutParams(-1, dp(52)).apply {
                    bottomMargin = dp(18)
                }
            )

            return input
        }

        // Ô nhập số tập
        val n = inputField(
            "Số tập",
            "Ví dụ: 1",
            ep?.getLong("number")?.toString().orEmpty(),
            android.text.InputType.TYPE_CLASS_NUMBER
        )

        // Ô nhập tên tập
        val t = inputField(
            "Tên tập phim",
            "Nhập tên tập phim",
            ep?.getString("title").orEmpty(),
            android.text.InputType.TYPE_CLASS_TEXT
        )

        // Ô nhập URL video
        val u = inputField(
            "URL video",
            "https://...",
            ep?.getString("videoUrl").orEmpty(),
            android.text.InputType.TYPE_CLASS_TEXT or
                    android.text.InputType.TYPE_TEXT_VARIATION_URI
        )

        // Ghi chú
        body.addView(
            label(
                "ⓘ  Đường dẫn video phải sử dụng HTTPS.",
                12f,
                Color.GRAY
            ).apply {
                setPadding(0, 0, 0, dp(20))
            }
        )

        // Nút lưu tập phim
        val save = label(
            "Lưu tập phim",
            15f,
            Color.WHITE,
            true
        ).apply {
            gravity = android.view.Gravity.CENTER
            background = rounded(red, 10)
        }

        body.addView(
            save,
            LinearLayout.LayoutParams(-1, dp(50)).apply {
                bottomMargin = dp(12)
            }
        )

        val g = generation

        save.setOnClickListener {

            val number = n.text.toString().trim().toLongOrNull()
            val title = t.text.toString().trim()
            val videoUrl = u.text.toString().trim()

            if (number == null || number < 1) {
                n.error = "Số tập phải lớn hơn 0"
                n.requestFocus()
                return@setOnClickListener
            }

            if (title.isBlank()) {
                t.error = "Vui lòng nhập tên tập phim"
                t.requestFocus()
                return@setOnClickListener
            }

            val uri = android.net.Uri.parse(videoUrl)

            if (!videoUrl.startsWith("https://") ||
                uri.host.isNullOrBlank()
            ) {
                u.error = "URL phải sử dụng HTTPS hợp lệ"
                u.requestFocus()
                return@setOnClickListener
            }

            save.isEnabled = false
            save.text = "Đang lưu..."

            val ref = ep?.reference
                ?: d.reference.collection("episodes").document()

            ref.set(
                mapOf(
                    "number" to number,
                    "title" to title,
                    "videoUrl" to videoUrl
                )
            ).addOnSuccessListener {

                toast("Đã lưu tập phim")

                if (g == generation) {
                    episodes(d)
                }

            }.addOnFailureListener {

                if (g == generation) {
                    save.isEnabled = true
                    save.text = "Lưu tập phim"
                    fail(it)
                }
            }
        }

        // Nút hủy bỏ
        val cancel = label(
            "Hủy bỏ",
            15f,
            Color.WHITE,
            true
        ).apply {
            gravity = android.view.Gravity.CENTER

            background = rounded(
                Color.TRANSPARENT,
                10,
                Color.rgb(65, 65, 65)
            )

            setOnClickListener {
                episodes(d)
            }
        }

        body.addView(
            cancel,
            LinearLayout.LayoutParams(-1, dp(48)).apply {
                bottomMargin = dp(20)
            }
        )
    }

    private fun users() {
        if (!admin) return

        screen("Danh sách người dùng")

        val red = Color.rgb(229, 9, 20)
        val dark = Color.rgb(32, 32, 32)
        val gray = Color.LTGRAY

        fun rounded(
            color: Int,
            radius: Int = 12
        ): android.graphics.drawable.GradientDrawable {
            return android.graphics.drawable.GradientDrawable().apply {
                setColor(color)
                cornerRadius = dp(radius).toFloat()
            }
        }

        fun label(
            value: String,
            size: Float,
            color: Int = Color.WHITE,
            bold: Boolean = false
        ): TextView {
            return TextView(this).apply {
                text = value
                textSize = size
                setTextColor(color)

                if (bold) {
                    setTypeface(
                        null,
                        android.graphics.Typeface.BOLD
                    )
                }
            }
        }

        // Nút quay lại
        val back = label(
            "‹ Quay lại quản trị",
            15f,
            gray
        ).apply {
            setPadding(0, dp(8), 0, dp(16))

            setOnClickListener {
                manage()
            }
        }

        body.addView(back)

        // Mô tả trang
        val subtitle = label(
            "Quản lý tài khoản trên hệ thống CineFlix",
            14f,
            gray
        ).apply {
            setPadding(0, 0, 0, dp(20))
        }

        body.addView(subtitle)

        val g = generation

        db.collection("users")
            .get()
            .addOnSuccessListener { result ->

                if (g != generation) {
                    return@addOnSuccessListener
                }

                val documents = result.documents

                val total = documents.size

                val adminCount = documents.count {
                    it.getString("role")
                        .equals("admin", ignoreCase = true)
                }

                val userCount = total - adminCount

                // Hàng thống kê
                val stats = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                }

                body.addView(
                    stats,
                    LinearLayout.LayoutParams(-1, -2).apply {
                        bottomMargin = dp(24)
                    }
                )

                fun statCard(number: Int, title: String) {

                    val card = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = android.view.Gravity.CENTER
                        background = rounded(dark)
                        setPadding(
                            dp(6),
                            dp(16),
                            dp(6),
                            dp(16)
                        )
                    }

                    val count = label(
                        number.toString(),
                        28f,
                        red,
                        true
                    )

                    val caption = label(
                        title,
                        11f,
                        gray
                    ).apply {
                        gravity = android.view.Gravity.CENTER
                        setPadding(0, dp(6), 0, 0)
                    }

                    card.addView(count)
                    card.addView(caption)

                    stats.addView(
                        card,
                        LinearLayout.LayoutParams(
                            0,
                            -1,
                            1f
                        ).apply {
                            setMargins(dp(3), 0, dp(3), 0)
                        }
                    )
                }

                statCard(total, "Tổng tài khoản")
                statCard(adminCount, "Quản trị viên")
                statCard(userCount, "Người dùng")

                // Tiêu đề danh sách
                val heading = label(
                    "Danh sách tài khoản",
                    20f,
                    Color.WHITE,
                    true
                ).apply {
                    setPadding(0, 0, 0, dp(8))
                }

                body.addView(heading)

                body.addView(
                    label(
                        "$total tài khoản",
                        13f,
                        gray
                    ).apply {
                        setPadding(0, 0, 0, dp(16))
                    }
                )

                // Trường hợp danh sách trống
                if (documents.isEmpty()) {

                    val empty = label(
                        "Chưa có người dùng nào.",
                        15f,
                        Color.GRAY
                    ).apply {
                        gravity = android.view.Gravity.CENTER
                        setPadding(0, dp(40), 0, dp(40))
                    }

                    body.addView(empty)

                    return@addOnSuccessListener
                }

                // Hiển thị từng người dùng
                documents.sortedByDescending {
                    it.getString("role")
                        .equals("admin", ignoreCase = true)
                }.forEach { d ->

                    val fullName = d.getString("fullName")
                        .orEmpty()
                        .ifBlank { "Người dùng CineFlix" }

                    val email = d.getString("email")
                        .orEmpty()

                    val role = d.getString("role")
                        .orEmpty()

                    val isAdmin = role.equals(
                        "admin",
                        ignoreCase = true
                    )

                    // Thẻ tài khoản
                    val card = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = android.view.Gravity.CENTER_VERTICAL
                        background = rounded(dark)

                        setPadding(
                            dp(14),
                            dp(16),
                            dp(14),
                            dp(16)
                        )
                    }

                    // Avatar tài khoản hiện tại
                    if (d.id == uid) {

                        val avatar = ImageView(this).apply {
                            setImageResource(R.drawable.avatar)
                            scaleType = ImageView.ScaleType.CENTER_CROP
                            background = rounded(dark, 50)
                            clipToOutline = true
                        }

                        card.addView(
                            avatar,
                            LinearLayout.LayoutParams(
                                dp(56),
                                dp(56)
                            )
                        )

                    } else {

                        // Avatar chữ cái cho tài khoản khác
                        val avatar = label(
                            fullName.take(1).uppercase(),
                            24f,
                            if (isAdmin) red else Color.WHITE,
                            true
                        ).apply {

                            gravity = android.view.Gravity.CENTER

                            background = rounded(
                                if (isAdmin) {
                                    Color.rgb(65, 25, 28)
                                } else {
                                    Color.rgb(55, 55, 55)
                                },
                                50
                            )
                        }

                        card.addView(
                            avatar,
                            LinearLayout.LayoutParams(
                                dp(56),
                                dp(56)
                            )
                        )
                    }

                    // Thông tin tài khoản
                    val info = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(dp(14), 0, 0, 0)
                    }

                    info.addView(
                        label(
                            fullName,
                            17f,
                            Color.WHITE,
                            true
                        )
                    )

                    info.addView(
                        label(
                            email,
                            13f,
                            gray
                        ).apply {
                            setPadding(0, dp(5), 0, dp(8))
                        }
                    )

                    // Nhãn vai trò
                    val roleBadge = label(
                        if (isAdmin) {
                            "Quản trị viên"
                        } else {
                            "Người dùng"
                        },
                        11f,
                        if (isAdmin) red else gray,
                        true
                    ).apply {

                        gravity = android.view.Gravity.CENTER

                        background = rounded(
                            if (isAdmin) {
                                Color.rgb(65, 25, 28)
                            } else {
                                Color.rgb(48, 48, 48)
                            },
                            6
                        )

                        setPadding(
                            dp(10),
                            dp(5),
                            dp(10),
                            dp(5)
                        )
                    }

                    info.addView(
                        roleBadge,
                        LinearLayout.LayoutParams(-2, -2)
                    )

                    card.addView(
                        info,
                        LinearLayout.LayoutParams(
                            0,
                            -2,
                            1f
                        )
                    )

                    body.addView(
                        card,
                        LinearLayout.LayoutParams(
                            -1,
                            -2
                        ).apply {
                            bottomMargin = dp(12)
                        }
                    )
                }
            }
            .addOnFailureListener {
                if (g == generation) {
                    fail(it)
                }
            }
    }
}
