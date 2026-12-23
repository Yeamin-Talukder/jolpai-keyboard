#pragma once

#include <unknwn.h>

#include <utility>

namespace jolpai {

/// Holds one reference to a COM object.
template <class T>
class ComPtr {
public:
    ComPtr() = default;
    ComPtr(T* p) : p_(p) { if (p_) p_->AddRef(); }
    ComPtr(const ComPtr& o) : ComPtr(o.p_) {}
    ComPtr(ComPtr&& o) noexcept : p_(std::exchange(o.p_, nullptr)) {}
    ~ComPtr() { reset(); }

    ComPtr& operator=(ComPtr o) noexcept {
        std::swap(p_, o.p_);
        return *this;
    }

    void reset() {
        if (T* p = std::exchange(p_, nullptr)) p->Release();
    }

    T* get() const { return p_; }
    T* operator->() const { return p_; }
    explicit operator bool() const { return p_ != nullptr; }

    /// For functions that give a new reference through a pointer.
    T** out() {
        reset();
        return &p_;
    }
    void** outVoid() { return reinterpret_cast<void**>(out()); }

    template <class U>
    ComPtr<U> as(REFIID iid) const {
        ComPtr<U> u;
        if (p_) p_->QueryInterface(iid, u.outVoid());
        return u;
    }

private:
    T* p_ = nullptr;
};

} // namespace jolpai
