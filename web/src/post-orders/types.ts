export type PostOrderStatus =
    | 'ACTIVE'
    | 'ARCHIVED'

export type PostOrderVersion = {
    id: string
    versionNumber: number
    originalFileName: string
    fileSizeBytes: number
    mimeType: string
    notes: string | null
    createdByEmployeeId: string
    createdAt: string
    publishedAt: string
}

export type PostOrder = {
    id: string
    clientId: string
    locationId: string
    title: string
    status: PostOrderStatus
    currentVersionId: string | null
    versions: PostOrderVersion[]
    createdAt: string
    updatedAt: string
}

export type CreatePostOrderInput = {
    clientId: string
    locationId: string
    title: string
    notes: string
    file: File
}

export type AddPostOrderVersionInput = {
    postOrderId: string
    notes: string
    file: File
}
