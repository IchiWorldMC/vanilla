// Функция копирования IP адреса
function copyIP() {
    const ipElement = document.querySelector('.ip');
    const textarea = document.createElement('textarea');
    textarea.value = ipElement.textContent;
    document.body.appendChild(textarea);
    textarea.select();
    document.execCommand('copy');
    document.body.removeChild(textarea);
    
    // Показываем уведомление
    const originalText = ipElement.textContent;
    ipElement.textContent = 'Скопировано!';
    setTimeout(() => {
        ipElement.textContent = originalText;
    }, 2000);
}

// Плавная прокрутка к якорям
document.querySelectorAll('a[href^="#"]').forEach(anchor => {
    anchor.addEventListener('click', function(e) {
        e.preventDefault();
        
        const targetId = this.getAttribute('href');
        const targetElement = document.querySelector(targetId);
        
        window.scrollTo({
            top: targetElement.offsetTop - 80,
            behavior: 'smooth'
        });
    });
});

// Мобильное меню
const mobileMenuBtn = document.querySelector('.mobile-menu-btn');
const navbar = document.querySelector('.navbar ul');

if (mobileMenuBtn) {
    mobileMenuBtn.addEventListener('click', () => {
        navbar.classList.toggle('active');
    });
}

// Анимация при прокрутке
const observerOptions = {
    root: null,
    rootMargin: '0px',
    threshold: 0.1
};

const observer = new IntersectionObserver((entries) => {
    entries.forEach(entry => {
        if (entry.isIntersecting) {
            entry.target.classList.add('animate');
        }
    });
}, observerOptions);

// Наблюдение за элементами для анимации
document.querySelectorAll('.feature-card, .gallery-item, .stat').forEach(el => {
    observer.observe(el);
});

// Добавление класса animate к элементам при загрузке
window.addEventListener('load', () => {
    document.querySelectorAll('.feature-card, .gallery-item, .stat').forEach(el => {
        el.classList.add('animate');
    });
});

// Работа с формой контактов
const contactForm = document.querySelector('.contact-form form');
if (contactForm) {
    contactForm.addEventListener('submit', function(e) {
        e.preventDefault();
        
        // Получаем значения полей формы
        const name = this.querySelector('input[type="text"]').value;
        const email = this.querySelector('input[type="email"]').value;
        const message = this.querySelector('textarea').value;
        
        // Здесь можно добавить отправку данных на сервер
        console.log('Данные формы:', { name, email, message });
        
        // Показываем сообщение об успешной отправке
        alert('Спасибо за ваше сообщение! Мы свяжемся с вами в ближайшее время.');
        this.reset();
    });
}

// Добавляем эффект hover для карточек функций
document.querySelectorAll('.feature-card').forEach(card => {
    card.addEventListener('mouseenter', function() {
        this.style.transform = 'translateY(-10px)';
    });
    
    card.addEventListener('mouseleave', function() {
        this.style.transform = 'translateY(0)';
    });
});

// Анимация счетчиков (если есть)
function animateValue(obj, start, end, duration) {
    let startTimestamp = null;
    const step = (timestamp) => {
        if (!startTimestamp) startTimestamp = timestamp;
        const progress = Math.min((timestamp - startTimestamp) / duration, 1);
        obj.innerHTML = Math.floor(progress * (end - start) + start);
        if (progress < 1) {
            window.requestAnimationFrame(step);
        }
    };
    window.requestAnimationFrame(step);
}

// Запуск анимации при прокрутке до секции
const statsSection = document.querySelector('.about-stats');
if (statsSection) {
    const statsObserver = new IntersectionObserver((entries) => {
        entries.forEach(entry => {
            if (entry.isIntersecting) {
                // Анимация чисел статистики
                const statNumbers = entry.target.querySelectorAll('h3');
                
                // Для демонстрации, просто добавим анимацию к первому элементу
                // В реальном приложении можно было бы анимировать все числа
                statNumbers.forEach(stat => {
                    if (!stat.classList.contains('animated')) {
                        stat.classList.add('animated');
                        const endValue = parseInt(stat.textContent.replace(/[^\d]/g, ''));
                        animateValue(stat, 0, endValue, 2000);
                    }
                });
                
                statsObserver.unobserve(entry.target);
            }
        });
    }, { threshold: 0.5 });
    
    statsObserver.observe(statsSection);
}

// Обработка нажатия на кнопки доната
document.querySelectorAll('.package .btn').forEach(button => {
    button.addEventListener('click', function(e) {
        e.preventDefault();
        const packageName = this.closest('.package').querySelector('h3').textContent;
        alert(`Вы выбрали пакет "${packageName}". Перенаправление на страницу оплаты...`);
        // Здесь можно добавить логику перехода к оплате
    });
});