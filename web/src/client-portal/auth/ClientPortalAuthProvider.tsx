import {
    createContext,
    useCallback,
    useContext,
    useEffect,
    useMemo,
    useState,
    type ReactNode,
} from 'react'

import {
    clientPortalApi,
    clientPortalStorage,
} from '../api/clientPortalApi'

import type {
    ClientPortalMe,
    ClientPortalPermission,
} from '../types'

type ClientPortalAuthValue = {
    user: ClientPortalMe | null
    loading: boolean
    login: (
        tenantCode: string,
        email: string,
        password: string,
    ) => Promise<void>
    logout: () => Promise<void>
    hasPermission: (
        permission: ClientPortalPermission,
    ) => boolean
}

const ClientPortalAuthContext =
    createContext<
        ClientPortalAuthValue | undefined
    >(undefined)

export function ClientPortalAuthProvider({
    children,
}: {
    children: ReactNode
}) {
    const [
        user,
        setUser,
    ] =
        useState<ClientPortalMe | null>(
            null,
        )

    const [
        loading,
        setLoading,
    ] = useState(true)

    const loadMe =
        useCallback(
            async () => {
                if (
                    !clientPortalStorage
                        .getToken()
                ) {
                    setUser(null)
                    setLoading(false)
                    return
                }

                try {
                    setUser(
                        await clientPortalApi.me(),
                    )
                } catch {
                    clientPortalStorage.clear()
                    setUser(null)
                } finally {
                    setLoading(false)
                }
            },
            [],
        )

    useEffect(
        () => {
            loadMe()
        },
        [loadMe],
    )

    async function login(
        tenantCode: string,
        email: string,
        password: string,
    ) {
        const response =
            await clientPortalApi.login(
                tenantCode,
                email,
                password,
            )

        clientPortalStorage.setToken(
            response.accessToken,
        )

        setUser(
            await clientPortalApi.me(),
        )
    }

    async function logout() {
        try {
            await clientPortalApi.logout()
        } finally {
            clientPortalStorage.clear()
            setUser(null)
        }
    }

    const value =
        useMemo<ClientPortalAuthValue>(
            () => ({
                user,
                loading,
                login,
                logout,
                hasPermission:
                    (permission) =>
                        user?.permissions.includes(
                            permission,
                        ) ??
                        false,
            }),
            [
                user,
                loading,
            ],
        )

    return (
        <ClientPortalAuthContext.Provider
            value={value}
        >
            {children}
        </ClientPortalAuthContext.Provider>
    )
}

export function useClientPortalAuth() {
    const context =
        useContext(
            ClientPortalAuthContext,
        )

    if (!context) {
        throw new Error(
            'useClientPortalAuth must be used inside ClientPortalAuthProvider.',
        )
    }

    return context
}
