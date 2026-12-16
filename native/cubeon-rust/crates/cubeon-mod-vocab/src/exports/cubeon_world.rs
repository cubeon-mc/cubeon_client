/// The structure box a piece's `bounding_box` answers, in world blocks.
pub use cubeon_core::bounding_box::BoundingBox;
pub use cubeon_core::equipment_slot::EquipmentSlot;
pub use cubeon_core::identifier::Identifier;
/// A level's key (`LevelDimension::Custom`).
pub use cubeon_core::level_key::LevelKey;
pub use cubeon_core::nbt::Compound;
pub use cubeon_core::nbt::Tag;
pub use cubeon_core::use_animation::UseAnimation;
pub use {
    cubeon_core::{
        connection_kind::ConnectionKind, dimension::Dimension as LevelDimension,
        neighbour_update::NeighbourUpdate,
    },
    cubeon_mod_runtime::attachments::{
        AttachmentCodec, AttachmentError, AttachmentForm, AttachmentPolicy, AttachmentStore,
        AttachmentType, AttachmentValue, AttachmentWrite, Holder,
    },
};
// hidden: the game's maps behind the store, not part of the mod surface
#[doc(hidden)]
pub use cubeon_mod_runtime::attachments::{AttachmentAccess, AttachmentHost, Attachments};
