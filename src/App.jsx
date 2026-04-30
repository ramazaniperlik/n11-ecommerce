import { useEffect, useState } from "react";
import keycloak, { initKeycloak } from "./keycloak";
import n11Logo from "./assets/images/logo.png";
import n11Icon from "./assets/icons/icon.png";
import electronicIcon from "./assets/icons/electronic.avif";
import fashionIcon from "./assets/icons/fashion.webp";
import homeIcon from "./assets/icons/home.avif";
import babyIcon from "./assets/icons/baby.webp";
import cosmeticIcon from "./assets/icons/cosmetic.avif";
import sportIcon from "./assets/icons/sport.webp";
import marketIcon from "./assets/icons/watch.webp";
import bookIcon from "./assets/icons/book.avif";

const categories = [
  { label: "Elektronik", icon: electronicIcon },
  { label: "Moda", icon: fashionIcon },
  { label: "Ev & Yaşam", icon: homeIcon },
  { label: "Anne & Bebek", icon: babyIcon },
  { label: "Kozmetik", icon: cosmeticIcon },
  { label: "Spor & Outdoor", icon: sportIcon },
  { label: "Süpermarket", icon: marketIcon },
  { label: "Kitap", icon: bookIcon },
];

const getInitialRoute = () => {
  if (window.location.hash.startsWith("#urun/")) {
    return { page: "detail", id: window.location.hash.replace("#urun/", "") };
  }
  if (window.location.hash === "#sepetim") return { page: "cart", id: null };
  if (window.location.hash === "#urun-ekle") return { page: "create", id: null };
  return { page: "list", id: null };
};

const parsePrice = (price) => {
  if (typeof price === "number") {
    return Number.isFinite(price) ? price : 0;
  }

  const raw = String(price ?? "").trim();
  if (!raw) return 0;

  // Para birimi, boşluk vb. karakterleri temizle
  let cleaned = raw.replace(/[^\d.,-]/g, "");

  // Hem nokta hem virgül varsa: son görüleni ondalık kabul et
  const lastComma = cleaned.lastIndexOf(",");
  const lastDot = cleaned.lastIndexOf(".");

  if (lastComma > -1 && lastDot > -1) {
    if (lastComma > lastDot) {
      // 1.234,56 -> 1234.56
      cleaned = cleaned.replace(/\./g, "").replace(",", ".");
    } else {
      // 1,234.56 -> 1234.56
      cleaned = cleaned.replace(/,/g, "");
    }
  } else if (lastComma > -1) {
    // 1234,56 veya 1.234,56
    cleaned = cleaned.replace(/\./g, "").replace(",", ".");
  } else {
    // 1234.56 veya 1,234
    cleaned = cleaned.replace(/,/g, "");
  }

  const value = Number(cleaned);
  return Number.isFinite(value) ? value : 0;
};

const getCartItemKey = (item) => {
  const productId = item?.productId ?? item?.id;
  if (productId !== undefined && productId !== null) return `id:${productId}`;
  const name = item?.productNameSnapshot || item?.name || "urun";
  const price = item?.productPriceSnapshot ?? item?.price ?? 0;
  return `fallback:${name}-${price}`;
};

const formatPrice = (price) => {
  const numeric = parsePrice(price);
  return numeric.toLocaleString("tr-TR", {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }) + " TL";
};

const getLocalCartCountMap = () => {
  try {
    const raw = localStorage.getItem("cart_items");
    const parsed = JSON.parse(raw || "[]");
    if (!Array.isArray(parsed)) return {};

    return parsed.reduce((acc, item) => {
      const key = getCartItemKey(item);
      acc[key] = (acc[key] || 0) + 1;
      return acc;
    }, {});
  } catch {
    return {};
  }
};

const getUniqueProductCount = (items) => {
  const uniqueIds = new Set(
    (Array.isArray(items) ? items : [])
      .map((item) => item?.productId ?? item?.id)
      .filter((id) => id !== undefined && id !== null)
      .map((id) => String(id))
  );

  return uniqueIds.size;
};

function App() {
  const [authState, setAuthState] = useState({
    initialized: false,
    authenticated: false,
    userName: "",
  });
  const [authError, setAuthError] = useState("");
  const [profileSyncError, setProfileSyncError] = useState("");
  const [route, setRoute] = useState(getInitialRoute);
  const [products, setProducts] = useState([]);
  const [productsLoading, setProductsLoading] = useState(false);
  const [productsError, setProductsError] = useState("");
  const [selectedProduct, setSelectedProduct] = useState(null);
  const [detailLoading, setDetailLoading] = useState(false);
  const [detailError, setDetailError] = useState("");
  const [createForm, setCreateForm] = useState({
    name: "",
    description: "",
    price: "",
    stock: "",
  });
  const [createLoading, setCreateLoading] = useState(false);
  const [createFeedback, setCreateFeedback] = useState({ type: "", message: "" });
  const [cartCount, setCartCount] = useState(0);
  const [cartItems, setCartItems] = useState([]);
  const [toast, setToast] = useState({ message: "", type: "warning" });
  const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || "http://localhost:8080";
  const CART_API_BASE_URL = API_BASE_URL;

  const getAuthHeaders = async () => {
    const headers = { "Content-Type": "application/json" };
    if (authState.authenticated) {
      await keycloak.updateToken(30);
      headers.Authorization = `Bearer ${keycloak.token}`;
    }
    return headers;
  };

  useEffect(() => {
    let favicon = document.querySelector("link[rel='icon']");
    if (!favicon) {
      favicon = document.createElement("link");
      favicon.setAttribute("rel", "icon");
      document.head.appendChild(favicon);
    }
    favicon.setAttribute("type", "image/png");
    favicon.setAttribute("href", n11Icon);

    let isMounted = true;

    const initAuth = async () => {
      try {
        const authenticated = await initKeycloak({
          onLoad: "check-sso",
          pkceMethod: "S256",
          checkLoginIframe: false,
        });

        let userName = "";
        if (authenticated) {
          await keycloak.updateToken(30);

          const endpoint = `${API_BASE_URL}/api/v1/users/me`;
          const syncResponse = await fetch(endpoint, {
            method: "GET",
            headers: {
              Authorization: `Bearer ${keycloak.token}`,
            },
          });

          if (!syncResponse.ok) {
            const rawError = await syncResponse.text();
            let errorMessage = `Profil sync başarısız (${syncResponse.status}) - ${endpoint}`;
            if (rawError) {
              errorMessage += `: ${rawError}`;
            }
            throw new Error(errorMessage);
          }

          const profile = await keycloak.loadUserProfile();
          userName = profile.firstName || profile.username || profile.email || "Kullanıcı";
        }

        if (isMounted) {
          setAuthState({ initialized: true, authenticated, userName });
        }
      } catch (error) {
        if (isMounted) {
          setAuthState({ initialized: true, authenticated: false, userName: "" });
          const message = error?.message || "Oturum kontrolünde hata oluştu.";
          setAuthError(message);
          setProfileSyncError(message);
        }
      }
    };

    initAuth();
    return () => {
      isMounted = false;
    };
  }, []);

  useEffect(() => {
    if (!toast.message) return;
    const timer = setTimeout(() => setToast({ message: "", type: "warning" }), 2500);
    return () => clearTimeout(timer);
  }, [toast.message]);

  const loadGuestCartFromLocalStorage = () => {
    const rawCart = localStorage.getItem("cart_items");
    if (!rawCart) {
      setCartItems([]);
      setCartCount(0);
      return;
    }

    try {
      const parsed = JSON.parse(rawCart);
      if (Array.isArray(parsed)) {
        setCartItems(parsed);
        setCartCount(getUniqueProductCount(parsed));
      } else {
        setCartItems([]);
        setCartCount(0);
      }
    } catch {
      setCartItems([]);
      setCartCount(0);
    }
  };

  const loadCartForAuthenticatedUser = async () => {
    try {
      await keycloak.updateToken(30);
      const userId = keycloak.tokenParsed?.sub || keycloak.subject;
      if (!userId) {
        loadGuestCartFromLocalStorage();
        return;
      }

      const response = await fetch(`${CART_API_BASE_URL}/api/v1/cart`, {
        method: "GET",
        headers: {
          "user-id": String(userId),
          Authorization: `Bearer ${keycloak.token}`,
        },
      });

      if (!response.ok) {
        throw new Error("Sepet bilgisi alınamadı.");
      }

      const data = await response.json();
      const remoteItems = Array.isArray(data)
        ? data
        : Array.isArray(data?.items)
          ? data.items
          : Array.isArray(data?.cartItems)
            ? data.cartItems
            : [];

      setCartItems((prevItems) => {
        const prevOrderMap = new Map(
          (Array.isArray(prevItems) ? prevItems : []).map((item, index) => [
            String(item?.productId ?? item?.id ?? `idx-${index}`),
            index,
          ])
        );

        const sortedRemoteItems = [...remoteItems].sort((a, b) => {
          const aKey = String(a?.productId ?? a?.id ?? "");
          const bKey = String(b?.productId ?? b?.id ?? "");
          const aIndex = prevOrderMap.has(aKey) ? prevOrderMap.get(aKey) : Number.MAX_SAFE_INTEGER;
          const bIndex = prevOrderMap.has(bKey) ? prevOrderMap.get(bKey) : Number.MAX_SAFE_INTEGER;
          return aIndex - bIndex;
        });

        return sortedRemoteItems;
      });

      setCartCount(getUniqueProductCount(remoteItems));
    } catch {
      // Auth kullanıcıda endpoint hata verirse fallback: local sepet
      loadGuestCartFromLocalStorage();
    }
  };

  useEffect(() => {
    if (!authState.initialized) return;

    if (authState.authenticated) {
      loadCartForAuthenticatedUser();
    } else {
      loadGuestCartFromLocalStorage();
    }

    const onStorage = (event) => {
      if (event.key !== "cart_items") return;
      if (authState.authenticated) return;
      loadGuestCartFromLocalStorage();
    };

    window.addEventListener("storage", onStorage);
    return () => window.removeEventListener("storage", onStorage);
  }, [authState.initialized, authState.authenticated]);

  useEffect(() => {
    const onHashChange = () => setRoute(getInitialRoute());
    window.addEventListener("hashchange", onHashChange);
    return () => window.removeEventListener("hashchange", onHashChange);
  }, []);

  const goToList = () => {
    window.location.hash = "#urunler";
    setRoute({ page: "list", id: null });
    setCreateFeedback({ type: "", message: "" });
  };

  const goToCreate = () => {
    window.location.hash = "#urun-ekle";
    setRoute({ page: "create", id: null });
    setCreateFeedback({ type: "", message: "" });
  };

  const goToDetail = (id) => {
    window.location.hash = `#urun/${id}`;
    setRoute({ page: "detail", id: String(id) });
  };

  const goToCart = () => {
    window.location.hash = "#sepetim";
    setRoute({ page: "cart", id: null });

    if (authState.authenticated) {
      loadCartForAuthenticatedUser();
    } else {
      loadGuestCartFromLocalStorage();
    }
  };

  const handleAddToCart = async (product) => {
    const productId = product?.id;
    const targetProduct = products.find((p) => String(p.id) === String(productId));
    const currentStock = Number(targetProduct?.stock ?? product?.stock ?? 0);

    if (!Number.isFinite(currentStock) || currentStock <= 0) {
      setToast({ message: "Bu üründen daha fazla ekleyemezsiniz!", type: "warning" });
      return;
    }

    if (authState.authenticated) {
      try {
        await keycloak.updateToken(30);
        const userId = keycloak.tokenParsed?.sub || keycloak.subject;
        if (!userId) throw new Error("Kullanıcı bilgisi alınamadı.");

        const payload = {
          productId: String(productId),
          quantity: "1",
        };

        const response = await fetch(`${CART_API_BASE_URL}/api/v1/cart/items`, {
          method: "POST",
          headers: {
            "Content-Type": "application/json",
            "user-id": String(userId),
            Authorization: `Bearer ${keycloak.token}`,
          },
          body: JSON.stringify(payload),
        });

        if (!response.ok) {
          const raw = await response.text();
          throw new Error(raw || "Sepete ekleme başarısız.");
        }

        await loadCartForAuthenticatedUser();
        setToast({ message: "Ürün Sepete Eklendi", type: "success" });
      } catch (error) {
        setToast({ message: error?.message || "Sepete ekleme başarısız.", type: "warning" });
        return;
      }
    } else {
      const rawCart = localStorage.getItem("cart_items");
      let current = [];
      try {
        const parsed = JSON.parse(rawCart || "[]");
        current = Array.isArray(parsed) ? parsed : [];
      } catch {
        current = [];
      }

      const next = [...current, product];
      localStorage.setItem("cart_items", JSON.stringify(next));
      setCartItems(next);
      setCartCount(getUniqueProductCount(next));
      setToast({ message: "Ürün Sepete Eklendi", type: "success" });
    }

    setProducts((prev) =>
      prev.map((p) =>
        String(p.id) === String(productId)
          ? { ...p, stock: Math.max(0, Number(p.stock || 0) - 1) }
          : p
      )
    );

    setSelectedProduct((prev) => {
      if (!prev || String(prev.id) !== String(productId)) return prev;
      return { ...prev, stock: Math.max(0, Number(prev.stock || 0) - 1) };
    });
  };

  const handleCartQuantityChange = async (itemKey, delta) => {
    if (authState.authenticated) {
      const groupedMapForAuth = cartItems.reduce((acc, item) => {
        const key = getCartItemKey(item);
        if (!acc[key]) {
          acc[key] = { item, quantity: 0 };
        }
        acc[key].quantity += 1;
        return acc;
      }, {});

      const targetForAuth = groupedMapForAuth[itemKey];
      if (!targetForAuth) return;

      const productId = targetForAuth.item?.productId ?? targetForAuth.item?.id;
      if (!productId) return;

      if (delta > 0) {
        const targetProduct = products.find((p) => String(p.id) === String(productId));
        const currentStock = Number(targetProduct?.stock ?? 0);
        if (!Number.isFinite(currentStock) || currentStock <= 0) {
          setToast({ message: "Bu üründen daha fazla ekleyemezsiniz!", type: "warning" });
          return;
        }
      }

      try {
        await keycloak.updateToken(30);
        const userId = keycloak.tokenParsed?.sub || keycloak.subject;
        if (!userId) throw new Error("Kullanıcı bilgisi alınamadı.");

        const operation = delta > 0 ? "INCREASE" : "DECREASE";
        const response = await fetch(`${CART_API_BASE_URL}/api/v1/cart/items/${productId}/quantity`, {
          method: "PATCH",
          headers: {
            "Content-Type": "application/json",
            "user-id": String(userId),
            Authorization: `Bearer ${keycloak.token}`,
          },
          body: JSON.stringify({ operation, amount: 1 }),
        });

        if (!response.ok) {
          const raw = await response.text();
          throw new Error(raw || "Sepet güncellenemedi.");
        }

        await loadCartForAuthenticatedUser();

        setProducts((prev) =>
          prev.map((p) =>
            String(p.id) === String(productId)
              ? {
                  ...p,
                  stock:
                    operation === "INCREASE"
                      ? Math.max(0, Number(p.stock || 0) - 1)
                      : Number(p.stock || 0) + 1,
                }
              : p
          )
        );

        setSelectedProduct((prev) => {
          if (!prev || String(prev.id) !== String(productId)) return prev;
          return {
            ...prev,
            stock:
              operation === "INCREASE"
                ? Math.max(0, Number(prev.stock || 0) - 1)
                : Number(prev.stock || 0) + 1,
          };
        });

        return;
      } catch (error) {
        setToast({ message: error?.message || "Sepet güncellenemedi.", type: "warning" });
        return;
      }
    }

    if (delta > 0) {
      const groupedMapForIncrease = cartItems.reduce((acc, item) => {
        const key = getCartItemKey(item);
        if (!acc[key]) {
          acc[key] = { item, quantity: 0 };
        }
        acc[key].quantity += 1;
        return acc;
      }, {});

      const targetForIncrease = groupedMapForIncrease[itemKey];
      if (!targetForIncrease) return;
      handleAddToCart(targetForIncrease.item);
      return;
    }

    const groupedMap = cartItems.reduce((acc, item) => {
      const key = getCartItemKey(item);
      if (!acc[key]) {
        acc[key] = { item, quantity: 0 };
      }
      acc[key].quantity += 1;
      return acc;
    }, {});

    const target = groupedMap[itemKey];
    if (!target) return;

    const nextQty = Math.max(0, target.quantity + delta);
    if (nextQty === target.quantity) return;
    target.quantity = nextQty;

    const nextFlat = Object.values(groupedMap).flatMap(({ item, quantity }) =>
      Array.from({ length: quantity }, () => item)
    );

    localStorage.setItem("cart_items", JSON.stringify(nextFlat));
    setCartItems(nextFlat);
    setCartCount(getUniqueProductCount(nextFlat));

    if (delta < 0 && target?.item?.id !== undefined && target?.item?.id !== null) {
      const productId = target.item.id;
      setProducts((prev) =>
        prev.map((p) =>
          String(p.id) === String(productId)
            ? { ...p, stock: Number(p.stock || 0) + Math.abs(delta) }
            : p
        )
      );

      setSelectedProduct((prev) => {
        if (!prev || String(prev.id) !== String(productId)) return prev;
        return { ...prev, stock: Number(prev.stock || 0) + Math.abs(delta) };
      });
    }
  };

  const fetchProducts = async () => {
    setProductsLoading(true);
    setProductsError("");
    try {
      const headers = await getAuthHeaders();
      const response = await fetch(`${API_BASE_URL}/api/v1/products`, {
        method: "GET",
        headers,
      });

      if (!response.ok) {
        const raw = await response.text();
        throw new Error(raw || "Ürünler alınamadı.");
      }

      const data = await response.json();
      const normalized = Array.isArray(data)
        ? data
        : Array.isArray(data?.content)
          ? data.content
          : [];

      // Sayfa yenilendiğinde sepetteki adetleri de dikkate alarak görünen stoğu düşür
      const cartCountMap = getLocalCartCountMap();
      const adjusted = normalized.map((product) => {
        const reservedQty = cartCountMap[getCartItemKey(product)] || 0;
        return {
          ...product,
          stock: Math.max(0, Number(product.stock || 0) - reservedQty),
        };
      });

      setProducts(adjusted);
    } catch (error) {
      setProductsError(error.message || "Ürünler yüklenirken hata oluştu.");
    } finally {
      setProductsLoading(false);
    }
  };

  const fetchProductDetail = async (id) => {
    if (!id) return;
    setDetailLoading(true);
    setDetailError("");
    setSelectedProduct(null);
    try {
      const headers = await getAuthHeaders();
      const response = await fetch(`${API_BASE_URL}/api/v1/products/${id}`, {
        method: "GET",
        headers,
      });

      if (!response.ok) {
        const raw = await response.text();
        throw new Error(raw || "Ürün detayı alınamadı.");
      }

      const data = await response.json();

      // Detay sayfasında da refresh sonrası görünen stok sepetle tutarlı olsun
      const cartCountMap = getLocalCartCountMap();
      const reservedQty = cartCountMap[getCartItemKey(data)] || 0;
      const adjustedDetail = {
        ...data,
        stock: Math.max(0, Number(data.stock || 0) - reservedQty),
      };

      setSelectedProduct(adjustedDetail);
    } catch (error) {
      setDetailError(error.message || "Ürün detayı yüklenirken hata oluştu.");
    } finally {
      setDetailLoading(false);
    }
  };

  useEffect(() => {
    if (route.page === "list") {
      fetchProducts();
    }
    if (route.page === "detail") {
      fetchProductDetail(route.id);
    }
  }, [route.page, route.id]);

  const handleLogout = async () => {
    await keycloak.logout({
      redirectUri: `${window.location.origin}${window.location.pathname}`,
    });
  };

  const handleLogin = async () => {
    await keycloak.login({
      redirectUri: `${window.location.origin}${window.location.pathname}`,
    });
  };

  const handleCreateChange = (e) => {
    const { name, value } = e.target;
    setCreateForm((prev) => ({ ...prev, [name]: value }));
  };

  const handleCreateSubmit = async (e) => {
    e.preventDefault();
    setCreateFeedback({ type: "", message: "" });
    setCreateLoading(true);
    try {
      const headers = await getAuthHeaders();
      const response = await fetch(`${API_BASE_URL}/api/v1/products`, {
        method: "POST",
        headers,
        body: JSON.stringify(createForm),
      });

      if (!response.ok) {
        const raw = await response.text();
        throw new Error(raw || "Ürün ekleme başarısız.");
      }

      setCreateForm({ name: "", description: "", price: "", stock: "" });
      setToast({ message: "Ürün Listeye Eklendi", type: "success" });
      goToList();
    } catch (error) {
      setCreateFeedback({ type: "error", message: error.message || "Ürün eklenemedi." });
    } finally {
      setCreateLoading(false);
    }
  };

  const renderPageContent = () => {
    if (route.page === "create") {
      return (
        <section className="content-card">
          <div className="content-header">
            <h3>Yeni Ürün Ekle</h3>
            <button type="button" onClick={goToList}>
              Listeye Dön
            </button>
          </div>
          <form className="product-form" onSubmit={handleCreateSubmit}>
            <input name="name" className="input" placeholder="Ürün Adı" value={createForm.name} onChange={handleCreateChange} required />
            <textarea name="description" className="textarea" placeholder="Ürün Açıklaması" value={createForm.description} onChange={handleCreateChange} required />
            <div className="two-col">
              <input name="price" className="input" placeholder="Fiyat (örn: 8.499)" value={createForm.price} onChange={handleCreateChange} required />
              <input name="stock" className="input" placeholder="Stok" value={createForm.stock} onChange={handleCreateChange} required />
            </div>
            {createFeedback.message && <p className={`form-feedback ${createFeedback.type}`}>{createFeedback.message}</p>}
            <button type="submit" className="submit-btn" disabled={createLoading}>
              {createLoading ? "Kaydediliyor..." : "Ürünü Kaydet"}
            </button>
          </form>
        </section>
      );
    }

    if (route.page === "detail") {
      return (
        <section className="content-card">
          <div className="content-header">
            <h3>Ürün Detayı</h3>
            <button type="button" onClick={goToList}>
              Listeye Dön
            </button>
          </div>
          {detailLoading && <p>Detay yükleniyor...</p>}
          {detailError && <p className="form-feedback error">{detailError}</p>}
          {selectedProduct && (
            <div className="detail-grid">
              <div><strong>Ürün Adı:</strong> {selectedProduct.name}</div>
              <div><strong>Fiyat:</strong> {formatPrice(selectedProduct.price)}</div>
              <div><strong>Stok:</strong> {selectedProduct.stock}</div>
              <div className="full"><strong>Açıklama:</strong> {selectedProduct.description}</div>
            </div>
          )}
        </section>
      );
    }

    if (route.page === "cart") {
      const groupedCartItems = authState.authenticated
        ? cartItems.map((item) => ({
            key: getCartItemKey(item),
            item,
            quantity: Math.max(0, Number(item?.quantity ?? 0)),
          }))
        : Object.values(
            cartItems.reduce((acc, item) => {
              const key = getCartItemKey(item);
              if (!acc[key]) {
                acc[key] = { key, item, quantity: 0 };
              }
              acc[key].quantity += 1;
              return acc;
            }, {})
          );

      const cartTotal = groupedCartItems.reduce(
        (acc, { item, quantity }) =>
          acc + parsePrice(item.productPriceSnapshot ?? item.price) * quantity,
        0
      );
      const shipping = cartItems.length > 0 ? 0 : 0;
      const grandTotal = cartTotal + shipping;

      return (
        <section className="cart-page">
          <div className="content-header">
            <h3 className="section-title">Sepetim ({cartItems.length} Ürün)</h3>
            <button type="button" className="add-product-btn" onClick={goToList}>
              Alışverişe Devam Et
            </button>
          </div>

          {cartItems.length === 0 ? (
            <article className="cart-empty-card">
              <h4>Sepetinizde ürün bulunmuyor.</h4>
              <p>Hemen ürünleri keşfet ve avantajlı fiyatlarla sepetini doldur.</p>
              <button type="button" onClick={goToList}>Ürünlere Git</button>
            </article>
          ) : (
            <div className="cart-layout">
              <section className="cart-items">
                {groupedCartItems.map(({ key, item, quantity }) => (
                  <article key={key} className="cart-item">
                    <div className="cart-thumb" />
                    <div className="cart-item-info">
                      <h4>{item.productNameSnapshot || item.name || "Ürün"}</h4>
                      <p>{item.description || "Seçtiğiniz ürün sepetinize eklendi."}</p>
                      <div className="cart-qty-control" aria-label="Adet kontrolü">
                        <button type="button" onClick={() => handleCartQuantityChange(key, -1)}>-</button>
                        <span>{quantity}</span>
                        <button type="button" onClick={() => handleCartQuantityChange(key, 1)}>+</button>
                      </div>
                    </div>
                    <strong>{formatPrice(parsePrice(item.productPriceSnapshot ?? item.price) * quantity)}</strong>
                  </article>
                ))}
              </section>

              <aside className="cart-summary">
                <h4>Sipariş Özeti</h4>
                <div><span>Ürünler Toplamı</span><strong>{formatPrice(cartTotal)}</strong></div>
                <div><span>Kargo</span><strong>{shipping === 0 ? "Ücretsiz" : formatPrice(shipping)}</strong></div>
                <div className="cart-summary-total"><span>Genel Toplam</span><strong>{formatPrice(grandTotal)}</strong></div>
                <button type="button">Ödemeye Geç</button>
              </aside>
            </div>
          )}
        </section>
      );
    }

    return (
      <section>
        <div className="content-header">
          <h3 className="section-title">Ürün Listesi</h3>
          <button type="button" className="add-product-btn" onClick={goToCreate}>
            Ürün Ekle
          </button>
        </div>

        {productsLoading && <p>Ürünler yükleniyor...</p>}
        {productsError && <p className="form-feedback error">{productsError}</p>}

        {!productsLoading && !productsError && (
          <div className="product-grid">
            {products.map((product) => (
              <article key={product.id} className="product-card">
                <span className="product-badge">Stok: {product.stock}</span>
                <button type="button" className="product-image" onClick={() => goToDetail(product.id)} aria-label={`${product.name} detayına git`} />
                <h4>{product.name}</h4>
                <p>{formatPrice(product.price)}</p>
                <button type="button" onClick={() => handleAddToCart(product)}>
                  Sepete Ekle
                </button>
              </article>
            ))}
          </div>
        )}
      </section>
    );
  };

  if (!authState.initialized) {
    return null;
  }

  return (
    <div className="home-page">
      <header className="home-header">
        <div className="home-container home-header-top">
          <a href="#" className="brand" aria-label="n11">
            <img src={n11Logo} alt="n11" className="brand-logo" />
          </a>

          <div className="search-box">
            <input type="text" placeholder="Ürün, kategori veya marka ara" />
            <button type="button">Ara</button>
          </div>

          <div className="home-user-actions">
            <button type="button" className="cart-shortcut user-action-item" aria-label="Sepetim" onClick={goToCart}>
              <span className="cart-icon" aria-hidden="true">
                <svg viewBox="0 0 24 24" fill="none">
                  <path d="M7 7h14l-2 8H9L7 5H3" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round"/>
                  <circle cx="10" cy="19" r="1.5" fill="currentColor" />
                  <circle cx="18" cy="19" r="1.5" fill="currentColor" />
                </svg>
              </span>
              <span>Sepetim</span>
              <span className="cart-count-badge">{cartCount}</span>
            </button>

            {authState.authenticated ? (
              <button type="button" className="user-action-item" onClick={handleLogout}>
                Çıkış Yap
              </button>
            ) : (
              <button type="button" className="user-action-item" onClick={handleLogin}>
                Giriş Yap
              </button>
            )}
          </div>
        </div>

        <nav className="home-container category-nav" aria-label="Kategoriler">
          {categories.map((category) => (
            <a key={category.label} href="#" className="category-link">
              <img src={category.icon} alt="" aria-hidden="true" className="category-icon" />
              <span>{category.label}</span>
            </a>
          ))}
          {authState.authenticated && <span className="category-greeting">Merhaba, {authState.userName}</span>}
        </nav>
      </header>

      <main className="home-container home-main">
        {authError && <p style={{ color: "#a83b3b", margin: 0 }}>{authError}</p>}
        {profileSyncError && <p style={{ color: "#a83b3b", margin: 0 }}>{profileSyncError}</p>}
        <section className="hero-grid">
          <article className="hero-banner">
            <p>n11'e Hoş Geldin</p>
            <h2>Binlerce üründe süper fırsatlar seni bekliyor!</h2>
            <button type="button">Alışverişe Başla</button>
          </article>
          <aside className="mini-cards">
            <div>
              <strong>Kampanyalar</strong>
              <span>%50'ye varan indirimler</span>
            </div>
            <div>
              <strong>Kuponlar</strong>
              <span>Sepette ekstra indirim</span>
            </div>
          </aside>
        </section>

        {renderPageContent()}
      </main>

      {toast.message && <div className={`toast-warning ${toast.type === "success" ? "toast-success" : ""}`}>{toast.message}</div>}
    </div>
  );
}

export default App;